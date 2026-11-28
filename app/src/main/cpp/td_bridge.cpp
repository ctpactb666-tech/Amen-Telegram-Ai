#include <jni.h>
#include <dlfcn.h>
#include <cstring>
#include <string>
#include <mutex>

namespace {
void* lib=nullptr;
int (*create_fn)()=nullptr;
void (*send_fn)(int,const char*)=nullptr;
const char* (*receive_fn)(double)=nullptr;
const char* (*execute_fn)(const char*)=nullptr;
std::once_flag once;
void init(){
 lib=dlopen("libtdjson.so",RTLD_NOW|RTLD_LOCAL);
 if(!lib)return;
 create_fn=reinterpret_cast<int(*)()>(dlsym(lib,"td_create_client_id"));
 send_fn=reinterpret_cast<void(*)(int,const char*)>(dlsym(lib,"td_send"));
 receive_fn=reinterpret_cast<const char*(*)(double)>(dlsym(lib,"td_receive"));
 execute_fn=reinterpret_cast<const char*(*)(const char*)>(dlsym(lib,"td_execute"));
 if(execute_fn)execute_fn("{\"@type\":\"setLogVerbosityLevel\",\"new_verbosity_level\":0}");
}
bool ready(){std::call_once(once,init);return create_fn&&send_fn&&receive_fn&&execute_fn;}
}
extern "C" JNIEXPORT jboolean JNICALL Java_ru_amen_telegram_TdNative_nativeAvailable(JNIEnv*,jobject){return ready()?JNI_TRUE:JNI_FALSE;}
extern "C" JNIEXPORT jint JNICALL Java_ru_amen_telegram_TdNative_create(JNIEnv*,jobject){return ready()?create_fn():0;}
extern "C" JNIEXPORT void JNICALL Java_ru_amen_telegram_TdNative_send(JNIEnv* env,jobject,jint client,jbyteArray data){
 if(!ready()||!data)return;
 const auto len=env->GetArrayLength(data);std::string value(static_cast<size_t>(len),'\0');
 env->GetByteArrayRegion(data,0,len,reinterpret_cast<jbyte*>(&value[0]));
 if(!env->ExceptionCheck())send_fn(client,value.c_str());
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_ru_amen_telegram_TdNative_receive(JNIEnv* env,jobject,jdouble timeout){
 if(!ready())return nullptr;
 const char* response=receive_fn(timeout);if(!response)return nullptr;
 const auto n=static_cast<jsize>(std::strlen(response));auto out=env->NewByteArray(n);
 if(out)env->SetByteArrayRegion(out,0,n,reinterpret_cast<const jbyte*>(response));return out;
}
