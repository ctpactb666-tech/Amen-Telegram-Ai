package ru.amen.telegram

internal object WebPrivacyPolicy {
 const val MODE="web_status_visibility"
 const val VERIFIED="web_status_verified"
 val modes=listOf("keep","hidden","contacts","open")
 fun mode(s:Store)=s.get(MODE,"keep").takeIf{it in modes}?:"keep"
 fun label(mode:String)=when(mode){"hidden"->"Никто";"contacts"->"Мои контакты";"open"->"Все";else->"Не менять"}
 fun ready(mode:String,verified:String)=mode=="keep"||(mode in modes&&verified==mode)
 fun ready(s:Store)=ready(mode(s),s.get(VERIFIED))
 fun select(s:Store,value:String){require(value in modes);if(mode(s)==value)return;s.putDurable(VERIFIED,"");s.putDurable(MODE,value)}
}
