#include <jni.h>
#include "llama.h"
#include <string>
#include <vector>
#include <memory>
#include <mutex>
#include <algorithm>
#include <limits>
#include <chrono>
#include <sched.h>

namespace {
std::mutex guard;
llama_model * model = nullptr;
std::once_flag init;
// Restrict only the calling thread to a subset of its existing CPU mask, and restore on every normal exit.
class ScopedAffinity {
 cpu_set_t previous{};
 bool changed=false;
 public:
 ScopedAffinity(JNIEnv* env,jintArray ids){
  if(!ids||sched_getaffinity(0,sizeof(previous),&previous)!=0)return;
  const auto count=env->GetArrayLength(ids);if(count<=0||count>256)return;
  std::vector<jint> cores(static_cast<size_t>(count));env->GetIntArrayRegion(ids,0,count,cores.data());if(env->ExceptionCheck())return;
  cpu_set_t requested;CPU_ZERO(&requested);
  for(auto id:cores){if(id<0||id>=CPU_SETSIZE||!CPU_ISSET(id,&previous))return;CPU_SET(id,&requested);}
  changed=sched_setaffinity(0,sizeof(requested),&requested)==0;
 }
 ~ScopedAffinity(){if(changed)sched_setaffinity(0,sizeof(previous),&previous);}
 ScopedAffinity(const ScopedAffinity&)=delete;
 ScopedAffinity& operator=(const ScopedAffinity&)=delete;
};
std::string bytes(JNIEnv * env,jbyteArray input){
 if(!input)return {};
 auto n=env->GetArrayLength(input);
 std::string s(static_cast<size_t>(n),'\0');
 if(n>0)env->GetByteArrayRegion(input,0,n,reinterpret_cast<jbyte*>(s.data()));
 return s;
}
void batch_set(llama_batch_ext * batch,const llama_token * tokens,int32_t count,llama_pos offset){
 llama_batch_ext_clear(batch);
 for(int32_t i=0;i<count;++i){
  auto index=llama_batch_ext_add_token(batch,0,tokens[i]);
  llama_pos pos=offset+i;
  llama_batch_ext_set_pos(batch,index,&pos);
 }
 llama_batch_ext_set_output_logits(batch,count-1,true);
}
}
extern "C" JNIEXPORT jboolean JNICALL Java_ru_amen_telegram_GgufEngine_load(JNIEnv* env,jobject,jbyteArray path){
 std::lock_guard<std::mutex> lock(guard);
 try{
  std::call_once(init,[]{llama_backend_init();});
  if(model){llama_model_free(model);model=nullptr;}
  const auto name=bytes(env,path);if(name.empty()||env->ExceptionCheck())return JNI_FALSE;
  auto p=llama_model_default_params();p.n_gpu_layers=0;
  model=llama_model_load_from_file(name.c_str(),p);
  return model?JNI_TRUE:JNI_FALSE;
 }catch(...){return JNI_FALSE;}
}
extern "C" JNIEXPORT void JNICALL Java_ru_amen_telegram_GgufEngine_closeNative(JNIEnv*,jobject){
 std::lock_guard<std::mutex> lock(guard);
 if(model){llama_model_free(model);model=nullptr;}
}
extern "C" JNIEXPORT jintArray JNICALL Java_ru_amen_telegram_GgufEngine_allowedCoresNative(JNIEnv* env,jobject){
 cpu_set_t allowed;std::vector<jint> cores;
 if(sched_getaffinity(0,sizeof(allowed),&allowed)==0){for(int i=0;i<CPU_SETSIZE&&i<256;++i)if(CPU_ISSET(i,&allowed))cores.push_back(i);}
 auto out=env->NewIntArray(static_cast<jsize>(cores.size()));if(out&&!cores.empty())env->SetIntArrayRegion(out,0,static_cast<jsize>(cores.size()),cores.data());return out;
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_ru_amen_telegram_GgufEngine_generateAffinityNative(JNIEnv* env,jobject,jbyteArray input,jint threads,jint limit,jint timeout_ms,jintArray cores){
 std::lock_guard<std::mutex> lock(guard);
 try{
  ScopedAffinity affinity(env,cores);if(env->ExceptionCheck())return nullptr;
  const auto deadline=std::chrono::steady_clock::now()+std::chrono::milliseconds(std::clamp(timeout_ms,15000,120000));
  const auto expired=[&]{return std::chrono::steady_clock::now()>=deadline;};
  if(!model||llama_model_has_encoder(model))return nullptr;
  auto prompt=bytes(env,input);
  if(env->ExceptionCheck()||prompt.empty()||prompt.size()>64000)return nullptr;
  const char* tmpl=llama_model_chat_template(model,nullptr);
  if(!tmpl)return nullptr;
  llama_chat_message msg{"user",prompt.c_str()};
  std::vector<char> formatted(prompt.size()+4096);
  int n=llama_chat_apply_template(tmpl,&msg,1,true,formatted.data(),formatted.size());
  if(n<0||n>128000)return nullptr;
  if(static_cast<size_t>(n)>formatted.size()){
   formatted.resize(n+1);n=llama_chat_apply_template(tmpl,&msg,1,true,formatted.data(),formatted.size());
   if(n<0||static_cast<size_t>(n)>formatted.size())return nullptr;
  }
  const auto* vocab=llama_model_get_vocab(model);
  int need=llama_tokenize(vocab,formatted.data(),n,nullptr,0,true,true);
  if(need>=0||need< -1900)return nullptr;
  std::vector<llama_token> tokens(static_cast<size_t>(-need));
  int count=llama_tokenize(vocab,formatted.data(),n,tokens.data(),tokens.size(),true,true);
  if(count<=0||expired())return nullptr;
  limit=std::clamp(limit,1,128);
  if(count+limit>2048)return nullptr;
  auto cp=llama_context_default_params();cp.n_ctx=2048;cp.n_batch=count;cp.n_threads=std::clamp(threads,1,4);cp.n_threads_batch=cp.n_threads;
  std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model,cp),llama_free);
  if(!ctx||expired())return nullptr;
  std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_chain_init(llama_sampler_chain_default_params()),llama_sampler_free);
  if(!sampler)return nullptr;
  llama_sampler_chain_add(sampler.get(),llama_sampler_init_greedy());
  std::unique_ptr<llama_batch_ext,decltype(&llama_batch_ext_free)> batch(llama_batch_ext_init(ctx.get()),llama_batch_ext_free);
  if(!batch)return nullptr;
  batch_set(batch.get(),tokens.data(),count,0);
  std::string out;
  llama_pos pos=count;
  for(int i=0;i<limit;++i){
   if(expired()||llama_process(ctx.get(),LLAMA_PROCESS_TYPE_DECODE,batch.get())!=0||expired())return nullptr;
   auto token=llama_sampler_sample(sampler.get(),ctx.get(),-1);
   if(llama_vocab_is_eog(vocab,token))break;
   char piece[512];int length=llama_token_to_piece(vocab,token,piece,sizeof(piece),0,false);
   if(length<0||length>512)return nullptr;
   out.append(piece,length);
   batch_set(batch.get(),&token,1,pos++);
  }
  if(expired())return nullptr;
  auto result=env->NewByteArray(static_cast<jsize>(out.size()));
  if(result&&!out.empty())env->SetByteArrayRegion(result,0,out.size(),reinterpret_cast<const jbyte*>(out.data()));
  return result;
 }catch(...){return nullptr;}
}
