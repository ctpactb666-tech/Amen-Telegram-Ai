package ru.amen.telegram

import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Build
import android.os.PowerManager

class AmenApplication:Application(){
 override fun onCreate(){
  super.onCreate()
  ConnectionProfiles.migrate(Store(applicationContext))
  Thread{runCatching{RootMaintenance.run(applicationContext,Store(applicationContext))}}.start()
  if(Build.VERSION.SDK_INT>=29){
   getSystemService(PowerManager::class.java).addThermalStatusListener{status->
    if(status>=PowerManager.THERMAL_STATUS_SEVERE)LocalEngine.requestRelease()
    else if(status>=PowerManager.THERMAL_STATUS_MODERATE)LocalEngine.requestTrim(this)
   }
  }
 }
 override fun onTrimMemory(level:Int){
  super.onTrimMemory(level)
  if(level==ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN){
   if(!AssistantService.running)LocalEngine.requestRelease()
  }else if(level>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)LocalEngine.requestRelease()
 }
 override fun onLowMemory(){super.onLowMemory();LocalEngine.requestRelease()}
}
