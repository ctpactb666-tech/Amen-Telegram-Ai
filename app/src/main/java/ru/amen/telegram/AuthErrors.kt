package ru.amen.telegram

internal object AuthErrors {
 fun describe(code: Int, message: String): String {
  val m = message.uppercase()
  return when {
   "PHONE_NUMBER_INVALID" in m -> "Неверный номер телефона. Введите номер с кодом страны, например +7…"
   "PHONE_NUMBER_BANNED" in m -> "Telegram заблокировал этот номер. Обратитесь в поддержку Telegram."
   "PHONE_CODE_INVALID" in m -> "Неверный код. Проверьте код из Telegram и попробуйте снова."
   "PHONE_CODE_EXPIRED" in m -> "Срок действия кода истёк. Отмените попытку и запросите новый код."
   "PASSWORD_HASH_INVALID" in m -> "Неверный пароль двухэтапной проверки. Попробуйте ещё раз."
   "API_ID_INVALID" in m || "API_ID_PUBLISHED_FLOOD" in m -> "Telegram не принял API ID или API Hash. Проверьте данные на my.telegram.org."
   "FLOOD" in m || code == 429 -> "Слишком много попыток. Подождите и попробуйте снова."
   "NETWORK" in m -> "Нет связи с Telegram. Проверьте подключение к интернету."
   else -> "Telegram отклонил запрос (код $code). Проверьте данные и попробуйте снова."
  }
 }
}
