package com.careerassistant.core.data.ai.demo

/** Turkish texts for [DemoQuestionBank], keyed by the English question text. */
internal object DemoQuestionBankTurkish {

    class Translation(
        val text: String,
        /** Terms a good Turkish answer is likely to use (tech terms stay as written in English). */
        val keywords: List<String>,
        val sample: String,
    )

    val questions: Map<String, Translation> = mapOf(
        // ---- Android -----------------------------------------------------------------
        "Walk me through the Activity lifecycle. What happens to your screen state on a configuration change such as rotation?" to Translation(
            text = "Bana Activity yaşam döngüsünü anlatır mısın? Ekran döndürme gibi bir configuration change olduğunda ekran durumuna ne olur?",
            keywords = listOf("onCreate", "onStart", "onResume", "onPause", "onStop", "onDestroy", "ViewModel", "SavedStateHandle", "yeniden oluştur"),
            sample = "Activity önce onCreate, onStart ve onResume'dan geçer; kapanırken de onPause, onStop ve onDestroy çağrılır. Döndürmede Activity yok edilip yeniden oluşturulur, bu yüzden yalnızca Activity'de tutulan her şey kaybolur. Ekran durumunu configuration change'lerden sağ çıkan bir ViewModel'de tutarım; process death'ten sonra da korunması gereken küçük girdi parçalarını ise SavedStateHandle'a ya da rememberSaveable'a koyarım.",
        ),
        "How do you structure a screen in Jetpack Compose so that state, business logic and UI stay separate?" to Translation(
            text = "Jetpack Compose'da bir ekranı, state, iş mantığı ve UI birbirinden ayrı kalacak şekilde nasıl yapılandırırsın?",
            keywords = listOf("ViewModel", "StateFlow", "state hoisting", "tek yönlü", "UI state", "event", "recomposition", "stateless"),
            sample = "State'i composable'ların dışına taşırım, yani state hoisting yaparım: ViewModel, StateFlow üzerinden tek bir immutable UI state sunar ve kullanıcı aksiyonlarını event olarak alır; böylece veri tek yönlü akar. Composable'lar bu state'in stateless fonksiyonlarıdır, bu da onları preview'lanabilir ve kolay test edilebilir kılar. İş kuralları ViewModel'in altındaki use case'lerde yaşar, yani UI sadece render eder ve aksiyonları iletir.",
        ),
        "How would you make an app work offline and sync changes when the connection returns?" to Translation(
            text = "Bir uygulamayı offline çalışacak ve bağlantı geri geldiğinde değişiklikleri senkronize edecek şekilde nasıl tasarlarsın?",
            keywords = listOf("Room", "single source of truth", "WorkManager", "çakışma", "senkron", "repository", "Flow", "retry"),
            sample = "Yerel veritabanını, örneğin Room'u, single source of truth yapardım: UI onu Flow ile gözlemler, repository de önce oraya yazar. Değişiklikler kuyruğa alınır ve network kısıtlarına sahip bir WorkManager işi bunları backoff ile retry ederek senkronize eder. Çakışmalar için her entity'ye net bir kural belirlerdim; örneğin sunucu zaman damgalarıyla last-write-wins ya da alanları birleştirmek. Gerçek çakışmaları da kullanıcıya gösterirdim.",
        ),
        "Your app's cold start time has doubled over the last few releases. How do you investigate and fix it?" to Translation(
            text = "Uygulamanın cold start süresi son birkaç sürümde iki katına çıktı. Bunu nasıl araştırır ve düzeltirsin?",
            keywords = listOf("Macrobenchmark", "Baseline Profiles", "trace", "Perfetto", "lazy", "başlat", "App Startup", "ölç"),
            sample = "Önce Macrobenchmark ile gerçek bir cihazda güvenilir şekilde ölçerim ve ilk frame'den önce main thread'de neyin çalıştığını görmek için Perfetto'da bir system trace kaydederim. Tipik suçlular Application.onCreate'te eager olarak başlatılan SDK'lar, ağır dependency graph'ları ve disk işlemleridir. Kritik olmayan işleri erteler ya da lazy başlatırım, Baseline Profiles eklerim ve regresyonlar sürümden önce yakalansın diye benchmark'ı CI'a eklerim.",
        ),
        "What is a ViewModel for, and what should not go into it?" to Translation(
            text = "ViewModel ne işe yarar ve içine neler konmamalı?",
            keywords = listOf("configuration change", "yaşam döngüsü", "UI state", "Context", "Activity", "leak", "viewModelScope"),
            sample = "ViewModel bir ekranın UI state'ini tutar ve hazırlar, configuration change'lerden sağ çıkar; viewModelScope da ekranın yaşam döngüsü tamamen sona erdiğinde işlerini iptal eder. İçinde Activity, Fragment, View ya da Context referansı tutulmamalı, çünkü bu memory leak'e yol açar. Mümkün olduğunca Android framework detaylarından da arındırırım ki kolayca unit test yazılabilsin.",
        ),
        "How would you split a large Android app into modules, and what trade-offs come with it?" to Translation(
            text = "Büyük bir Android uygulamasını modüllere nasıl bölersin ve bunun getirdiği trade-off'lar nelerdir?",
            keywords = listOf("feature modül", "core", "build süre", "bağımlı", "API", "sınır", "convention plugin", "navigation"),
            sample = "Feature'a ve katmana göre bölerdim: ekranlar için feature modülleri; data, domain, design system ve ortak UI için core modülleri. Feature'lar birbirine asla bağımlı olmaz. Bu, daha kısa incremental build süreleri, net sahiplik ve zorunlu kılınan modül sınırları sağlar. Bedeli ise daha fazla build konfigürasyonu, ki burada convention plugin'ler yardımcı olur, ve feature'lar arası navigation'dır; onu da app modülü birbirine bağlar.",
        ),
        // ---- Kotlin ------------------------------------------------------------------
        "How does Kotlin's null safety work, and when would you use !!?" to Translation(
            text = "Kotlin'in null safety mekanizması nasıl çalışır ve !! operatörünü ne zaman kullanırsın?",
            keywords = listOf("nullable", "?.", "?:", "let", "smart cast", "NullPointerException", "platform type"),
            sample = "Tipler varsayılan olarak non-null'dır, nullable tipler ise ? gerektirir; böylece derleyici null'ı safe call'larla, Elvis operatörüyle, let ile ya da bir kontrolden sonra smart cast ile ele almaya zorlar. !! operatörünü neredeyse hiç kullanmam, çünkü derleme zamanı garantisini olası bir NullPointerException'a çevirir; en fazla testlerde kullanırım. Java'dan gelen platform type'lar null'ın hâlâ sızabildiği ana yerdir, bu yüzden onları sınırda annotate eder ya da kontrol ederim.",
        ),
        "Explain structured concurrency in Kotlin coroutines. How do cancellation and errors propagate?" to Translation(
            text = "Kotlin coroutine'lerinde structured concurrency'yi açıklar mısın? İptal ve hatalar nasıl yayılır?",
            keywords = listOf("scope", "Job", "iptal", "SupervisorJob", "CancellationException", "coroutineScope", "launch", "async"),
            sample = "Her coroutine bir scope içinde çalışır ve child coroutine'ler parent'larının Job'ına bağlıdır; bu yüzden bir scope, child'ları bitmeden bitemez ve onu iptal etmek hepsini iptal eder. Hata veren bir child, SupervisorJob ya da supervisorScope ile izole edilmedikçe parent'ını ve kardeşlerini iptal eder. Bu iptal mekanizması kooperatiftir ve CancellationException kullanır, bu yüzden bu exception'ı asla bir catch bloğunda yutmam.",
        ),
        "What is the difference between a cold Flow, a StateFlow and a SharedFlow? When do you use each?" to Translation(
            text = "Cold Flow, StateFlow ve SharedFlow arasındaki fark nedir? Hangisini ne zaman kullanırsın?",
            keywords = listOf("cold", "hot", "collector", "replay", "conflate", "stateIn", "event", "state"),
            sample = "Normal bir Flow cold'dur: her collector için yeniden çalışır. StateFlow hot'tur, her zaman bir değeri vardır ve güncellemeleri conflate eder, bu yüzden UI state için idealdir. SharedFlow da hot'tur ama replay'i yapılandırılabilir ve başlangıç değeri yoktur; bu da tek seferlik event'lere ya da broadcast'e uyar. Repository'den gelen cold bir Flow'u genellikle ViewModel'de stateIn ile StateFlow'a çeviririm.",
        ),
        "When would you choose a sealed class over an enum?" to Translation(
            text = "Ne zaman enum yerine sealed class tercih edersin?",
            keywords = listOf("sealed", "exhaustive", "when", "state", "data", "alt sınıf", "enum"),
            sample = "Enum, aynı yapıya sahip sabit bir değerler kümesi için uygundur. Sealed class ya da sealed interface ise farklı data taşıyan sabit bir alt sınıf kümesi için uygundur; örneğin Loading, data içeren Success ve hata sebebini taşıyan Error gibi state'ler. İkisi de when ifadelerini exhaustive yapar, böylece bir durumu unuttuğumda derleyici bana söyler.",
        ),
        "How do you design a public Kotlin API for a library so it stays easy to evolve?" to Translation(
            text = "Bir kütüphanenin public Kotlin API'sini, kolayca evrilebilecek şekilde nasıl tasarlarsın?",
            keywords = listOf("binary compatibility", "internal", "default argüman", "explicit API", "interface", "versiyon", "deprecation"),
            sample = "Explicit API mode ve varsayılan olarak internal kullanarak public yüzeyi küçük tutarım; implementation sınıflarını açmak yerine interface'leri ve factory fonksiyonlarını tercih ederim. Public API'de data class kullanmaktan kaçınırım, çünkü alanlar değiştiğinde generate edilen metotları uyumluluğu bozar. Değişiklikler deprecation döngülerinden geçer ve CI'daki bir binary compatibility validator yanlışlıkla yapılan kırılmaları yakalar.",
        ),
        // ---- Java --------------------------------------------------------------------
        "What is the contract between equals and hashCode, and what goes wrong if you break it?" to Translation(
            text = "equals ile hashCode arasındaki sözleşme nedir ve bunu bozarsan ne ters gider?",
            keywords = listOf("equals", "hashCode", "HashMap", "HashSet", "tutarlı", "immutable", "bucket"),
            sample = "equals'a göre eşit olan iki nesne aynı hashCode'u döndürmek zorundadır. Bu kural bozulursa HashMap ve HashSet gibi hash tabanlı koleksiyonlar eşit nesneleri farklı bucket'lara koyar; aramalar başarısız olur ve duplicate kayıtlar ortaya çıkar. İkisini de tutarlı olacak şekilde aynı immutable alanlara dayandırırım ya da bunları doğru şekilde generate eden record'ları kullanırım.",
        ),
        "How do you make code thread-safe in Java? Compare synchronized, volatile and the java.util.concurrent tools." to Translation(
            text = "Java'da kodu nasıl thread-safe yaparsın? synchronized, volatile ve java.util.concurrent araçlarını karşılaştırır mısın?",
            keywords = listOf("synchronized", "volatile", "görünürlük", "atomic", "ConcurrentHashMap", "lock", "immutable", "ExecutorService"),
            sample = "volatile yalnızca tek bir değişkenin görünürlüğünü garanti eder, atomic bileşik işlemleri değil. synchronized hem karşılıklı dışlama hem de görünürlük sağlar ama lock çekişmesine yol açabilir. Pratikte immutable nesneleri, sayaçlar için atomic sınıfları, paylaşılan map'ler için ConcurrentHashMap'i ve işleri çalıştırmak için ExecutorService ya da virtual thread'leri tercih ederim; paylaşılan mutable state'i de minimumda tutarım.",
        ),
        "How does garbage collection work in the JVM, and how would you diagnose a memory leak?" to Translation(
            text = "JVM'de garbage collection (çöp toplama) nasıl çalışır ve bir memory leak'i nasıl teşhis edersin?",
            keywords = listOf("heap", "generational", "GC root", "heap dump", "referans", "profiler", "young", "old"),
            sample = "JVM, artık GC root'lardan erişilemeyen nesneleri geri kazanır; bunun için kısa ömürlü nesneleri young generation'da ucuza toplayan generational collector'lar kullanır. Java'da leak, nesnelerin istemeden erişilebilir kalması demektir; örneğin static cache'ler ya da listener'lar üzerinden tutulan referanslar yüzünden. Zaman içinde heap kullanımını izler, bir heap dump alır ve nesneleri neyin tuttuğunu bulmak için Eclipse MAT gibi bir araç ya da bir profiler kullanırım.",
        ),
        "How would you design a REST service in Spring Boot to stay reliable when a downstream dependency is slow?" to Translation(
            text = "Spring Boot'ta, downstream bir bağımlılık yavaşladığında da güvenilir kalacak bir REST servisini nasıl tasarlarsın?",
            keywords = listOf("timeout", "circuit breaker", "retry", "bulkhead", "fallback", "Resilience4j", "idempotent", "izleme"),
            sample = "Her dış çağrıya açık timeout'lar koyar, yalnızca idempotent işlemler için backoff'lu retry ekler ve bağımlılığı, örneğin Resilience4j ile bir circuit breaker'a sarardım; böylece bağımlılık çöktüğünde hızlıca fail ederiz. Bulkhead'ler yavaş bir bağımlılığın tüm thread'leri tüketmesini engeller, bir fallback ya da cache'lenmiş yanıt da ana akışın çalışmaya devam etmesini sağlar. Latency ve hata oranları üzerindeki metrikler, alarmlar ve izleme bize bunun ne zaman yaşandığını söyler.",
        ),
        "What is the difference between an interface and an abstract class in Java?" to Translation(
            text = "Java'da interface ile abstract class arasındaki fark nedir?",
            keywords = listOf("interface", "abstract", "default metot", "state", "birden fazla", "kalıtım", "constructor"),
            sample = "Interface bir sözleşme tanımlar, birbiriyle ilgisiz birçok sınıf tarafından implement edilebilir ve Java 8'den beri default metotlara sahip olabilir ama instance state tutamaz. Abstract class ise state ve constructor barındırabilir, implementasyon paylaşabilir; ancak bir sınıf yalnızca tek bir sınıfı extend edebilir, yani çoklu kalıtım yoktur, oysa birden fazla interface implement edilebilir. Yetenekler için interface, ilişkili sınıflar gerçek bir davranışı paylaştığında abstract class kullanırım.",
        ),
        // ---- General software engineering ------------------------------------------------
        "How do you decide what to test, and at which level: unit, integration or end-to-end?" to Translation(
            text = "Neyi test edeceğine ve hangi seviyede (unit, integration ya da end-to-end) test edeceğine nasıl karar verirsin?",
            keywords = listOf("unit", "integration", "end-to-end", "test piramid", "hızlı", "fake", "mock", "güven"),
            sample = "Test piramidini takip ederim: iş mantığı için çok sayıda hızlı unit test, veritabanı ya da network gibi sınırlar için daha az integration test ve kritik kullanıcı akışları için az sayıda end-to-end test. Implementasyon detaylarını değil davranışı test ederim ve derin mock'lar yerine fake'leri tercih ederim; böylece refactor ettiğimde testler güvenilir kalır.",
        ),
        "Design a URL shortener. What are the main components and how does it scale?" to Translation(
            text = "Bir URL kısaltıcı tasarla. Ana bileşenleri neler ve nasıl ölçeklenir?",
            keywords = listOf("hash", "base62", "veritabanı", "cache", "redirect", "okuma ağırlıklı", "çakışma", "shard"),
            sample = "Temelde kısa bir kodu uzun bir URL'e eşleyen bir servis var. Çakışmaları önlemek için kodları base62 ile encode edilmiş benzersiz bir ID'den üretir, eşlemeyi key-value tipinde bir veritabanında saklar ve trafik büyük ölçüde okuma ağırlıklı olduğu için redirect'leri bir cache üzerinden sunardım. Ölçeklemek için koda göre shard'lar, önüne bir CDN ya da edge cache koyar ve redirect'ler hızlı kalsın diye analitiği asenkron işlerdim.",
        ),
        "Tell me how you debug a bug that only happens in production." to Translation(
            text = "Sadece production'da ortaya çıkan bir bug'ı nasıl debug ettiğini anlat.",
            keywords = listOf("log", "metrik", "reproduce", "hipotez", "izleme", "feature flag", "rollback", "postmortem"),
            sample = "Kanıtlardan başlarım: ne zaman ve kimde olduğunu daraltmak için log'lara, metriklere, trace'lere, crash raporlarına ve izleme araçlarına bakarım. Ardından bir hipotez kurar ve production'a benzer veri ya da konfigürasyonla reproduce etmeye çalışırım. Kullanıcılar etkileniyorsa önce etkiyi azaltırım, örneğin rollback yaparak ya da bir feature flag'i kapatarak; sonra kök nedeni düzeltir, bir test ekler ve kısa bir postmortem yazarım.",
        ),
        "How do you approach a large refactoring of a legacy system without stopping feature work?" to Translation(
            text = "Feature geliştirmeyi durdurmadan legacy bir sistemin büyük çaplı refactoring'ine nasıl yaklaşırsın?",
            keywords = listOf("kademeli", "strangler", "test", "feature flag", "risk", "metrik", "paydaş", "sınır"),
            sample = "Big-bang bir yeniden yazımdan kaçınırım. Önce ilgili alanın etrafına characterization testleri eklerim, ardından kademeli olarak refactor ederim; çoğu zaman strangler pattern ile: yeni kod net bir sınırın ve interface'in arkasında durur, trafik feature flag'lerle yavaş yavaş yeni koda taşınır. Hedefleri ve başarı metriklerini paydaşlarla birlikte belirler, her sprint'in sabit bir kısmını buna ayırırım; böylece risk düşük kalırken feature geliştirme de devam eder.",
        ),
        "What makes a good code review, both as the author and as the reviewer?" to Translation(
            text = "Hem kodu yazan hem de review eden açısından iyi bir code review nasıl olur?",
            keywords = listOf("küçük", "bağlam", "açıklama", "test", "okunabilir", "nazik", "soru", "otomatik"),
            sample = "Kodu yazan olarak değişiklikleri küçük tutar, açıklamada nedenini, yani bağlamı anlatır ve testleri de eklerim. Reviewer olarak doğruluğa, tasarıma ve okunabilirliğe odaklanır, dikte etmek yerine nazik bir dille soru sorar ve formatlamayı otomatik araçlara bırakırım. Amaç kapı bekçiliği yapmak değil, ortak anlayış ve daha iyi kod.",
        ),
        // ---- Behavioral --------------------------------------------------------------
        "Tell me about a project you are proud of. What was your role and what was the result?" to Translation(
            text = "Gurur duyduğun bir projeden bahset. Senin rolün neydi ve sonuç ne oldu?",
            keywords = listOf("durum", "rol", "ben", "sonuç", "etki", "ekip", "zor", "öğren"),
            sample = "[şirket]'te durum şuydu: ödeme akışımızda kullanıcıların yarıda bırakma oranı yüksekti. Benim rolüm ödeme ekranının yeniden tasarımını sahiplenmekti: kullanıcıların nerede ayrıldığını analiz ettim, daha kısa bir akış önerdim ve ekipten iki arkadaşla birlikte geliştirdim. Bir deney kapsamında yayına aldık ve sonuç olarak bir ay içinde tamamlanma oranı belirgin şekilde arttı; bu, gelire de doğrudan etki etti. Bununla gurur duyuyorum, çünkü işi veriden sürüme kadar ben yürüttüm ve tasarımı erken dahil etmeyi öğrendim.",
        ),
        "Describe a time you disagreed with a teammate or your manager. How did you handle it?" to Translation(
            text = "Bir ekip arkadaşınla ya da yöneticinle fikir ayrılığına düştüğün bir durumu anlat. Bunu nasıl ele aldın?",
            keywords = listOf("dinle", "veri", "uzlaş", "sonuç", "saygı", "bakış açı", "karar", "öğren"),
            sample = "[proje] üzerinde çalışırken tech lead'im yeni bir kütüphane eklemek istiyordu, bense uygulama boyutundan endişeliydim. Fikrine saygı duyarak önce gerekçelerini dinledim ve bakış açısını anlamaya çalıştım, ardından boyut etkisini ölçüp daha hafif bir alternatif önerdim. İkisini bir spike'ta denemekte uzlaştık ve rakamlara göre karar verdik. Sonuç iyi oldu; veri ortaya koymanın anlaşmazlıkları ortak kararlara dönüştürdüğünü öğrendim.",
        ),
        "Tell me about a time something you shipped went wrong. What did you do?" to Translation(
            text = "Yayına aldığın bir şeyin ters gittiği bir zamanı anlat. Ne yaptın?",
            keywords = listOf("sorumlu", "rollback", "ilet", "kök neden", "postmortem", "önle", "kullanıcı", "öğren"),
            sample = "Sorumlu olduğum bir sürüm, eski cihazlardaki bazı kullanıcılarda crash'lere yol açtı. Durumu hemen ekibe ilettim, rollout'u durdurduk ve aynı gün bir fix yayınladık. Postmortem'i ben yönettim: kök neden test edilmemiş bir API seviyesiydi, bu yüzden o cihazları test matrisimize ekledik ve kademeli rollout politikası getirdik. Sorumluluğu açıkça üstlendim; bu süreç değişikliği benzer sorunları önledi ve buradan çok şey öğrendim.",
        ),
        "How have you helped a less experienced engineer grow?" to Translation(
            text = "Daha az deneyimli bir mühendisin gelişmesine nasıl yardımcı oldun?",
            keywords = listOf("mentor", "pair", "geri bildirim", "hedef", "sorumlu", "ilerle", "güven", "review"),
            sample = "Ekibime katılan junior bir geliştiriciye mentorluk yaptım. Hedefleri birlikte belirledik, ilk feature'larında pair programming yaptık, sonra küçük bir modülün sorumluluğunu ona kademeli olarak devrettim; kodunu review ederken sadece düzeltme vermek yerine açıklamalarla geri bildirim verdim ve ilerlemesini düzenli konuştuk. Altı ay içinde feature'ları kendi başına yönetir hale geldi. Ona güvenmeyi ve tarzımı onun en iyi öğrendiği şekle uyarlamayı öğrendim.",
        ),
        "Tell me about a time you had to learn something new quickly." to Translation(
            text = "Yeni bir şeyi hızlıca öğrenmen gereken bir zamanı anlat.",
            keywords = listOf("öğren", "plan", "dokümantasyon", "danış", "pratik", "deadline", "sonuç", "uygula"),
            sample = "Ekibimiz Jetpack Compose'a geçtiğinde yeni bir ekran geliştirmeden önce iki haftam vardı. Kendime bir plan yaptım: resmi dokümantasyonu ve codelab'leri bitirdim, pratik olsun diye mevcut küçük bir ekranı yeniden yazdım ve bir meslektaşıma danışıp kodumu review etmesini istedim. Sonuç olarak yeni ekranı deadline'dan önce teslim ettim, ardından öğrendiklerimi ekiple kısa bir oturumda paylaştım ve sonraki ekranlarda da uyguladım.",
        ),
        "Describe a situation where you had to balance quality against a tight deadline." to Translation(
            text = "Kaliteyi sıkışık bir deadline'a karşı dengelemek zorunda kaldığın bir durumu anlat.",
            keywords = listOf("trade-off", "öncelik", "kapsam", "paydaş", "technical debt", "ilet", "sonuç", "takip"),
            sample = "Bir partner entegrasyonu için sabit bir lansman tarihimiz vardı. Product manager ile işi olmazsa olmazlar ve olsa iyi olurlar diye ayırıp öncelikleri ve kapsamı netleştirdim; kritik yol için testleri ve hata yönetimini korudum, kestiğimiz köşeleri de sahipleri atanmış ticket'lar olarak kaydettim ve paydaşlara açıkça ilettim. Sonuç olarak zamanında yayına çıktık ve technical debt'i bir sonraki sprint'te takip edip temizledik, çünkü trade-off açıktı ve üzerinde anlaşılmıştı.",
        ),
    )

    /** Same keys as DemoQuestionBank.followUps. */
    val followUps: Map<String, String> = linkedMapOf(
        "Room" to "Room'dan bahsettin. Uygulama sürümleri arasında veritabanı şeması değişikliklerini nasıl yönetirsin?",
        "WorkManager" to "WorkManager'dan bahsettin. Bu arka plan işini nasıl güvenilir ve test edilebilir hale getirirsin?",
        "StateFlow" to "StateFlow'dan bahsettin. Navigation ya da snackbar gibi tek seferlik event'leri bunun yanında nasıl yönetirsin?",
        "Compose" to "Compose'dan bahsettiğine göre, gereksiz recomposition'ları nasıl bulur ve düzeltirsin?",
        "Hilt" to "Hilt'ten bahsettin. Testlerde bağımlılıkları fake'lerle nasıl değiştirirsin?",
        "cache" to "Cache'lemeden bahsettin. Cache'teki verinin ne zaman bayatladığına nasıl karar verirsin?",
        "microservice" to "Microservice'lerden bahsettin. Servisler arasında veri tutarlılığını nasıl sağlarsın?",
        "feature flag" to "Feature flag'lerden bahsettin. Birikip teknik borca dönüşmelerini nasıl önlersin?",
        "test" to "Testten bahsettin. O durumda sana en çok güveni hangi tür test verdi, neden?",
    )
}
