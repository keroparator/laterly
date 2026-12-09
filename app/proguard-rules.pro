# Jsoup, isteğe bağlı re2j bağımlılığına referans veriyor; kullanmıyoruz.
-dontwarn com.google.re2j.**
# OkHttp isteğe bağlı TLS sağlayıcıları
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
# Jsoup çoklu sürüm sınıfları (java.net.http) Android'da kullanılmaz.
-dontwarn java.net.http.**
-dontwarn org.jspecify.**
