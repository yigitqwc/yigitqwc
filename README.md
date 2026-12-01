# Yigvex Android — test uygulamasi

Bu proje https://yigvex.vercel.app/ adresini Android WebView icinde acar.
GitHub/Vercel'deki web dosyalariniz ve Firebase yapiniz degismez. Uygulamanin icinde mevcut siteye ait gercek hesap ve veriler gorulur; Android WebView'de ilk kullanimda yeniden giris gerekebilir.

## GitHub Actions ile APK (Android Studio gerekmez)

1. Once web sitenizde yeni V5.2 `yigvex.html` dosyasini yayinlayin ve kontrol edin. Eski `index.html` ve V5.1 Firebase kurallari aynen kalabilir.
2. GitHub'da **yeni, ayri bir repository** olusturun: `yigvex-android`. Mevcut Vercel sitesinin reposunu degistirmeyin.
3. ZIP'i klasore cikarin. Icerdeki `.github`, `app`, `.gitignore`, `build.gradle`, `settings.gradle`, `gradle.properties` ve `README.md` dosyalarini yeni reponun ANA dizinine yukleyin. Gizli `.github` klasorunun da yuklendiginden emin olun. Web arayuzunde klasorlerin icindeki dosyalari tek tek olusturmak yerine Git kullanmak daha kolaydir.
4. Reponun Actions sekmesinde `Yigvex Android APK` is akisini secin. Ilk push otomatik baslatmadiysa `Run workflow` secenegiyle baslatin.
5. Basarili is akisini acin. Artifacts bolumunden `Yigvex-Android-APK` dosyasini indirin ve ZIP'ten `Yigvex-Android-Test.apk` dosyasini cikarin.
6. APK'yi Android telefonunuza aktarip acin. Android'in normal uygulama kurulum izinlerini kendiniz onaylayin. Bu bir debug/test APK'sidir; Google Play yayini icin release imzalama ve guncel magazaya kabul gereksinimleri ayrica gerekir.

Git ile ornek (ZIP'ten cikarilan proje dizininde, kendi yeni deponuzun adresini kullanin):

```
git init
git add .
git commit -m "Yigvex Android"
git branch -M main
git remote add origin https://github.com/KULLANICI/yigvex-android.git
git push -u origin main
```

## Android Studio ile alternatif

Projeyi Android Studio'da acin, JDK 17, Android SDK 35 ve Gradle 8.11.1 kullanin. Gerekirse Gradle dagitimini Android Studio'da veya yerel Gradle kurulumunuzda secin. `gradle :app:assembleDebug` komutu APK'yi `app/build/outputs/apk/debug/` altina olusturur. Gradle wrapper JAR dosyasi bu pakette yoktur; GitHub Actions gerekli Gradle surumunu kurar.

## Davranis ve sinirlar

- Uygulama adi Yigvex; paket `com.yigvex.app`; secilen orijinal metalik logo (Android maskelerine uygun boyutlandirma).
- HTTPS Vercel adresi, JavaScript, DOM storage, normal geri tusu, ag hatasi ekrani, Android dosya secici.
- Yalnizca izinli HTTPS ana alan adi uygulamada acilir. Diger HTTP/HTTPS baglantilari kullanici tiklamasiyla dis tarayiciya yonlendirilir. Sertifika hatasi atlanmaz, JavaScript-native kopru yoktur.
- Galeriden gorsel secme icin sistem dosya secici kodu mevcuttur; gercek cihazda yukleme ve Firebase oturumu sinanmalidir. Kamera yakalama, arka planda push bildirimleri, blob dosyalarinin yerel indirimi ve iOS bu paket kapsaminda degildir. Site ici bildirimler mevcut web sistemiyle calisir.
- Debug imzasi GitHub'un gecici derleme ortamina baglidir; farkli derlemelerin imzasi degisebilir. Kalici uygulama guncellemesi icin tek release imzalama anahtari gerekir; bunu GitHub'a acik yuklemeyin.
- Bu ortamda Android SDK/Gradle ve gerekli ag erisimi olmadigi icin APK olusturulmadi; GitHub Actions is akisi da burada calistirilamadi. Derleme ve fiziksel Android cihaz testi gerekir.
- Vercel'deki yeni surum test edilmeden herkese acik dagitmayin. Once normal/owner oturumlarini, mesaj gizliligini, gorsel yuklemeyi, geri tusunu ve yeniden baglanmayi sinayin. Ortak owner kodunu guclendirin ve guvenlik kurallarini gercek Firebase'de test edin. APK sahibi olmak owner yetkisi vermez; yetkilendirme web/Firebase kurallarina baglidir.
