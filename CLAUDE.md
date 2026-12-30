# Ajan talimatları

Bu depoda kod yazan yapay zekâ ajanının (Claude) uyacağı kurallar.

## Proje
- `arka-uc/`: Java 17, Spring Boot. `ml/`: Python, scikit-learn. `frontend/`: React, TypeScript.
- Neyin yapılacağı `SPEC.md`'dedir. Orada olmayan özellik eklenmez; gerekiyorsa önce SPEC değişir.

## Çalışma biçimi
1. Her değişiklik ayrı dalda yapılır ve PR ile gelir. `main`'e doğrudan yazılmaz.
2. PR açıklamasında ilgili KK numarası, ne değiştiği ve nasıl denendiği yazar.
3. PR'ı ajan değil, bir ekip üyesi inceler ve birleştirir.
4. Davranış değişiyorsa aynı PR'da testi de değişir. Test adında KK numarası bulunur.
5. Denenmemiş bir şey "çalışıyor" diye yazılmaz; neyin denenmediği açıkça belirtilir.

## Kod kuralları
- Sınıf, değişken ve ekran yazıları Türkçe. Açıklama satırı "ne"yi değil "neden"i anlatır.
- Geri alınamayan hiçbir müdahale kullanıcı onayı olmadan çalışmaz.
- Dil modeline giden her metin `Maske` sınıfından geçer.
- Parola, bot anahtarı ve API anahtarı koda ya da günlüğe yazılmaz; `.env`'den okunur, `.env` depoya girmez.
- Örnek veriden gelen her olay ekranda "Örnek veri" etiketi taşır.

## Hatalardan çıkan kurallar
- **Veritabanı nesneleri kimlik numarasıyla karşılaştırılır.** JPA'da `save()` farklı bir kopya döndürebilir;
  nesneyi `Set` içinde tutmak aynı olayı üç kez saydırdı ve üç bildirim ürettirdi (KK-2).
- **Kayıt ve bildirim akışı gerçek veritabanıyla test edilir.** Yukarıdaki hatayı, aynı nesneyi geri döndüren
  sahte depo gizledi.
- **Bildirim testinde mesajın gittiği değil, kaç kez gittiği denetlenir.**
