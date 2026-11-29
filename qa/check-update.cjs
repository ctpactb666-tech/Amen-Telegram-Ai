"use strict";
const PACKAGE = "ru.amen.telegram";
function parseBadging(output) {
 const line = output.split(/\r?\n/).find(s => s.startsWith("package: "));
 if (!line) throw new Error("APK metadata not found");
 const attr = key => new RegExp("(?:^|\\s)" + key + "='([^']*)'").exec(line)?.[1];
 const name = attr("name"), code = attr("versionCode"), major = attr("versionCodeMajor") || "0";
 if (!name || !/^\d+$/.test(code || "") || !/^\d+$/.test(major)) throw new Error("Invalid APK metadata");
 if (BigInt(code) > 4294967295n || BigInt(major) > 2147483647n) throw new Error("Invalid version code");
 return { name, code: (BigInt(major) << 32n) + BigInt(code), version: attr("versionName") || "?" };
}
function parseCertificates(output) {
 const certificates = [...output.matchAll(/^Signer #(\d+) certificate SHA-256 digest:\s*([a-fA-F0-9]{64})\s*$/gm)];
 if (!certificates.length) throw new Error("No verified APK signer");
 if (new Set(certificates.map(m => m[1])).size !== certificates.length) throw new Error("Ambiguous signer metadata");
 return certificates.map(m => m[2].toLowerCase()).sort();
}
function checkUpdate(old, next) {
 if (old.name !== PACKAGE || next.name !== PACKAGE) return "Package ID mismatch";
 if (next.code <= old.code) return "New versionCode must be higher";
 if (!old.certs.length || !next.certs.length || old.certs.join(",") !== next.certs.join(",")) return "Signing certificate mismatch; DO NOT uninstall the installed app";
 return null;
}
function selfTest(log) {
 let count=0;
 const assert=(value,label)=>{if(!value)throw new Error("FAIL: "+label);log("PASS: "+label);count++};
 const a="ab".repeat(32),b="cd".repeat(32);
 const old={...parseBadging("package: name='ru.amen.telegram' versionCode='61' versionName='0.35.8'"),certs:[a]};
 const next={...old,code:62n,version:"0.35.9"};
 assert(old.code===61n,"versionCode parsed");
 assert(old.version==="0.35.8","versionName parsed");
 assert(parseBadging("package: name='ru.amen.telegram' versionCode='2' versionCodeMajor='1'").code===4294967298n,"long version code parsed");
 assert(parseCertificates("Signer #1 certificate SHA-256 digest: "+a.toUpperCase()+"\r\n")[0]===a,"certificate normalization");
 assert(parseCertificates("Signer #1 certificate SHA-256 digest: "+b+"\nSigner #2 certificate SHA-256 digest: "+a).join(",")===[a,b].join(","),"signer order normalized");
 assert(checkUpdate(old,next)===null,"matching package, higher version, same signer");
 assert(checkUpdate(old,{...next,code:61n})!==null,"same version rejected");
 assert(checkUpdate(old,{...next,code:60n})!==null,"downgrade rejected");
 assert(checkUpdate(old,{...next,name:"ru.amen.other"})!==null,"different package rejected");
 assert(checkUpdate(old,{...next,certs:[b]})!==null,"different certificate rejected");
 assert(checkUpdate(old,{...next,certs:[a,b]})!==null,"extra signer rejected");
 assert(checkUpdate(old,{...next,certs:[]})!==null,"missing signer rejected");
 let rejected=false;try{parseCertificates("unverified")}catch{rejected=true}
 assert(rejected,"unverified certificate metadata rejected");
 rejected=false;try{parseBadging("broken")}catch{rejected=true}
 assert(rejected,"broken APK metadata rejected");
 log("Passed "+count+" synthetic update checks.");
 return count;
}

function main() {
 if (process.argv[2]==="--self-test") { selfTest(console.log); return; }
 const [oldPath,newPath,sdkArg]=process.argv.slice(2);
 const sdk=sdkArg||process.env.ANDROID_SDK_ROOT||process.env.ANDROID_HOME;
 if(!oldPath||!newPath||!sdk) throw new Error("Usage: node qa/check-update.cjs OLD.apk NEW.apk [ANDROID_SDK_ROOT]");
 const fs=require("node:fs"), path=require("node:path"), cp=require("node:child_process");
 const tools=path.join(sdk,"build-tools","35.0.0");
 const aapt=path.join(tools,process.platform==="win32"?"aapt2.exe":"aapt2");
 const signer=path.join(tools,"lib","apksigner.jar");
 function run(command,args) {return cp.execFileSync(command,args,{encoding:"utf8",timeout:60000,maxBuffer:4*1024*1024,stdio:["ignore","pipe","pipe"]});}
 function inspect(file) {
  const apk=path.resolve(file);
  if(!fs.statSync(apk).isFile())throw new Error("Not an APK file");
  const meta=parseBadging(run(aapt,["dump","badging",apk]));
  const certs=parseCertificates(run("java",["-jar",signer,"verify","--print-certs",apk]));
  return {...meta,certs};
 }
 const old=inspect(oldPath), next=inspect(newPath);
 console.log("Installed/old APK:",old.name,old.version,String(old.code),old.certs.join(", "));
 console.log("Candidate APK:",next.name,next.version,String(next.code),next.certs.join(", "));
 const problem=checkUpdate(old,next);
 if(problem)throw new Error(problem);
 console.log("PASS: package, version and signing certificate match update requirements.");
 console.log("No APK was installed and no user data was changed. Android/device migration still needs testing.");
}
if(require.main===module){try{main()}catch(e){console.error("BLOCKED:",e.message);process.exitCode=1}}
module.exports={parseBadging,parseCertificates,checkUpdate,selfTest};
