"use strict";
const REQUIRED=["lib/arm64-v8a/libamen_gguf.so"];
function buildManifest(meta,certs,entries,variant,expected,source,sha256,bytes,commit){
 if(!["basic","full-arm64"].includes(variant))throw new Error("Unknown build variant");
 if(meta.name!=="ru.amen.telegram"||meta.version!==source.version||String(meta.code)!==source.code)throw new Error("APK version/package differs from Gradle");
 if(!/^[0-9]+(?:\.[0-9]+){2}$/.test(meta.version))throw new Error("Unexpected version name");
 if(certs.length!==1||!/^[a-f0-9]{64}$/.test(certs[0]))throw new Error("Expected one verified signing certificate");
 if(expected&&expected!==certs[0])throw new Error("Configured update certificate mismatch");
 if(entries.some(n=>/\/(libtdjson|libamen_td)\.so$/.test(n)))throw new Error("Retired Telegram native transport in APK");
 const native=REQUIRED.filter(name=>entries.includes(name));
 if(variant==="full-arm64"&&native.length!==REQUIRED.length)throw new Error("Full APK missing native bridges");
 if(variant==="basic"&&native.length!==0)throw new Error("Basic APK contains unexpected native bridges");
 if(!/^[a-f0-9]{64}$/.test(sha256)||!Number.isSafeInteger(bytes)||bytes<=0)throw new Error("Invalid APK digest or size");
 if(!/^[a-f0-9]{40}$/.test(commit))throw new Error("Missing source commit");
 return {packageId:meta.name,versionName:meta.version,versionCode:String(meta.code),variant,filename:"Amen-Telegram-AI-"+meta.version+"-"+source.code+"-"+variant+".apk",sha256,bytes,signingCertificateSha256:certs[0],persistentCertificateVerified:Boolean(expected),sourceCommit:commit,tdlib:false,gguf:variant==="full-arm64",deviceTested:false};
}
function selfTest(log){
 let count=0;
 const assert=(v,label)=>{if(!v)throw new Error("FAIL "+label);log("PASS "+label);count++};
 const meta={name:"ru.amen.telegram",version:"0.35.11",code:64n},a="ab".repeat(32),b="cd".repeat(32),source={version:"0.35.11",code:"64"};
 const args=[meta,[a],REQUIRED,"full-arm64",a,source,b,1024,"ef".repeat(20)];
 const run=(changes={})=>buildManifest(...args.map((v,i)=>Object.hasOwn(changes,i)?changes[i]:v));
 const rejects=changes=>{try{run(changes);return false}catch{return true}};
 assert(run().filename==="Amen-Telegram-AI-0.35.11-64-full-arm64.apk","versioned filename");
 assert(run().persistentCertificateVerified,"matching persistent fingerprint");
 assert(!run({4:""}).persistentCertificateVerified,"unconfigured signing not trusted");
 assert(rejects({4:b}),"wrong signer rejected");
 assert(rejects({1:[a,b]}),"multiple signers rejected");
 assert(rejects({0:{...meta,code:63n}}),"stale APK rejected");
 assert(rejects({0:{...meta,name:"ru.amen.other"}}),"wrong package rejected");
 assert(rejects({2:[]}),"incomplete full build rejected");
 assert(rejects({3:"basic"}),"basic with native bridges rejected");
 assert(!run({2:[],3:"basic"}).gguf,"basic marked without GGUF");
 assert(rejects({6:"invalid"}),"invalid hash rejected");
 assert(!run().deviceTested,"device testing not implied");
 log("Passed "+count+" packaging policy checks.");
 return count;
}

function main(){
 if(process.argv[2]==="--self-test"){selfTest(console.log);return}
 const variant=process.argv[2],fs=require("node:fs"),path=require("node:path"),cp=require("node:child_process"),crypto=require("node:crypto");
 const {parseBadging,parseCertificates}=require("../qa/check-update.cjs");
 const root=path.resolve(__dirname,".."),apk=path.join(root,"app/build/outputs/apk/debug/app-debug.apk");
 const sdk=process.env.ANDROID_SDK_ROOT||process.env.ANDROID_HOME;
 if(!sdk)throw new Error("Android SDK path required");
 const tools=path.join(sdk,"build-tools","35.0.0");
 const run=(cmd,args)=>cp.execFileSync(cmd,args,{encoding:"utf8",timeout:60000,maxBuffer:4*1024*1024});
 const meta=parseBadging(run(path.join(tools,"aapt2"),["dump","badging",apk]));
 const certs=parseCertificates(run("java",["-jar",path.join(tools,"lib","apksigner.jar"),"verify","--print-certs",apk]));
 const entries=run("unzip",["-Z1",apk]).split(/\r?\n/);
 const gradle=fs.readFileSync(path.join(root,"app/build.gradle.kts"),"utf8");
 const source={version:gradle.match(/versionName\s*=\s*"([^"]+)"/)?.[1],code:gradle.match(/versionCode\s*=\s*(\d+)/)?.[1]};
 const digest=crypto.createHash("sha256"),fd=fs.openSync(apk,"r");
 try{const buf=Buffer.alloc(1024*1024);for(let n;(n=fs.readSync(fd,buf,0,buf.length,null))>0;)digest.update(buf.subarray(0,n))}finally{fs.closeSync(fd)}
 const report=buildManifest(meta,certs,entries,variant,process.env.AMEN_SIGNING_CERT_SHA256||"",source,digest.digest("hex"),fs.statSync(apk).size,process.env.GITHUB_SHA||"");
 const output=path.join(root,"dist-apk");fs.mkdirSync(output,{recursive:true});
 fs.copyFileSync(apk,path.join(output,report.filename),fs.constants.COPYFILE_EXCL);
 fs.writeFileSync(path.join(output,"build-info.json"),JSON.stringify(report,null,2)+"\n",{flag:"wx"});
 fs.writeFileSync(path.join(output,"SHA256SUMS.txt"),report.sha256+"  "+report.filename+"\n",{flag:"wx"});
 console.log(JSON.stringify(report,null,2));
 if(!report.persistentCertificateVerified)console.log("TEST BUILD: update compatibility not guaranteed. Do not uninstall an existing application.");
}
if(require.main===module){try{main()}catch(e){console.error("Packaging blocked:",e.message);process.exitCode=1}}
module.exports={buildManifest,selfTest};
