package com.example.data.catalog

import com.example.R
import com.example.data.model.Comic
import com.example.data.model.ComicCategory
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicPanelSpec
import com.example.data.model.ComicSourceType

/**
 * 12 legally original multilingual comic series created exclusively for Comic World,
 * covering every requested language (hi, en, ja, ko, zh, bn, ta, te, mr, es, fr, ar)
 * and all 5 categories (Adventure, Fantasy, Comedy, Mystery, Superhero).
 */
object OriginalComicsCatalog {

    private fun buildChapter(
        comicId: String,
        num: Int,
        title: String,
        accent: Long,
        pages: List<List<ComicPanelSpec>>,
        format: ComicFormat = ComicFormat.WEBP
    ): ComicChapter {
        val pageCount = pages.size + 1 // cover page + story pages
        return ComicChapter(
            id = "${comicId}_ch$num",
            comicId = comicId,
            number = num,
            title = title,
            pageCount = pageCount,
            estimatedBytes = pageCount * 210_000L,
            format = format,
            panelsByPage = pages
        )
    }

    private fun panel(
        caption: String,
        speaker: String,
        dialogue: String,
        accent: Long,
        mood: String
    ) = ComicPanelSpec(caption, dialogue, speaker, accent, mood)

    val comics: List<Comic> by lazy {
        listOf(
            // 1. English — Superhero
            Comic(
                id = "orig_sky_guardians",
                title = "Sky Guardians",
                author = "Aarav Mehta & Studio CW",
                description = "High above Neo-Solis, an armored courier awakens the Solar Mantle to defend the floating skyways from a blackout storm.",
                category = ComicCategory.SUPERHERO,
                languageCode = "en",
                licenseLabel = "Original · CC BY-NC 4.0",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_sky_guardians_1798790454387,
                accentColorHex = 0xFFFFB830L,
                secondaryColorHex = 0xFF0E7490L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_sky_guardians",
                        num = 1,
                        title = "Dawn Ignition",
                        accent = 0xFFFFB830L,
                        pages = listOf(
                            listOf(
                                panel("SECTOR 7 SKYLINE · 05:42 AM", "KIRA", "The wind turbines stopped spinning. The whole spire is going dark!", 0xFFFFB830L, "WHOOSH!"),
                                panel("HIGH ALTITUDE LAUNCH", "ORION", "Locking boots to amber thrust. Hold on, Neo-Solis!", 0xFF2ED3C6L, "KRAKOOM!")
                            ),
                            listOf(
                                panel("CLOUD DECK 4", "KIRA", "Thermal spike dead ahead — it's drawing lightning straight into the harbor!", 0xFFFF5D5DL, "ZZZAP!"),
                                panel("CORE OVERRIDE", "ORION", "Redirecting the arc through my visor shield. One shot!", 0xFFFFB830L, "FLARE!")
                            ),
                            listOf(
                                panel("ABOVE THE SMOG", "ORION", "Grid frequency is stabilizing. We bought the city another sunrise.", 0xFF2ED3C6L, "HUMMM"),
                                panel("CLIFFHANGER · TO BE CONTINUED", "UNKNOWN VOICE", "One guardian? Fascinating. Send the second fleet.", 0xFFFF5D5DL, "PING...")
                            )
                        )
                    ),
                    buildChapter(
                        comicId = "orig_sky_guardians",
                        num = 2,
                        title = "Cloudbreaker Signal",
                        accent = 0xFF2ED3C6L,
                        pages = listOf(
                            listOf(
                                panel("OLD OBSERVATORY", "KIRA", "That distress beacon wasn't human. It's echoing from 12,000 meters.", 0xFF2ED3C6L, "BEEP!"),
                                panel("ASCENT", "ORION", "Then let's see who forgot to turn their headlights off.", 0xFFFFB830L, "FWOOM!")
                            ),
                            listOf(
                                panel("THE SILVER WING", "ORION", "A glider made of woven quartz? Wait — someone's piloting it!", 0xFFFFB830L, "SWISH!"),
                                panel("NEXT ISSUE: SKY ALLIANCE", "LYRA", "You're late, Solar Runner. The storm wall just cracked.", 0xFF2ED3C6L, "CLANG!")
                            )
                        )
                    )
                )
            ),

            // 2. Hindi — Superhero / Adventure
            Comic(
                id = "orig_agni_rakshak",
                title = "सूर्य रक्षक",
                author = "रोहन वर्मा",
                description = "भविष्य के सुनहरे नगर में एक युवा वैज्ञानिक प्रकाश कवच पहनकर बादलों के ऊपर शहर की रक्षा करता है।",
                category = ComicCategory.SUPERHERO,
                languageCode = "hi",
                licenseLabel = "मूल कॉमिक · निःशुल्क",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_sky_guardians_1798790454387,
                accentColorHex = 0xFFFF7A30L,
                secondaryColorHex = 0xFF0F766EL,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_agni_rakshak",
                        num = 1,
                        title = "आकाश की पहली उड़ान",
                        accent = 0xFFFF7A30L,
                        pages = listOf(
                            listOf(
                                panel("प्रभात नगर · सुबह 6:00 बजे", "अर्जुन", "ऊर्जा टावर की रोशनी कम हो रही है — हमें तुरंत उड़ना होगा!", 0xFFFF7A30L, "धड़ाम!"),
                                panel("बादलों के ऊपर", "मीरा", "कवच पूरी तरह चार्ज है। बाईं ओर तेज़ तूफान आ रहा है!", 0xFF2ED3C6L, "सन्न!")
                            ),
                            listOf(
                                panel("अंतिम मोड़", "अर्जुन", "मैंने सौर ढाल खोल दी है। पूरा शहर अब सुरक्षित है!", 0xFFFFB830L, "चमक!"),
                                panel("अगला अध्याय जल्द", "रहस्यमयी आवाज़", "यह तो बस शुरुआत है, सूर्य रक्षक...", 0xFFFF5D5DL, "गूंज...")
                            )
                        )
                    )
                )
            ),

            // 3. Japanese — Fantasy
            Comic(
                id = "orig_jade_dragon_ja",
                title = "翡翠の龍と灯籠",
                author = "高橋 蓮",
                description = "霧に包まれた山脈の奥、浮かぶ神殿へ続く道で少年が小さな提灯と翡翠の龍に出会う幻想冒険譚。",
                category = ComicCategory.FANTASY,
                languageCode = "ja",
                licenseLabel = "オリジナル · 無料",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_jade_dragon_1798790453090,
                accentColorHex = 0xFF34D399L,
                secondaryColorHex = 0xFF065F46L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_jade_dragon_ja",
                        num = 1,
                        title = "浮島の鐘の音",
                        accent = 0xFF34D399L,
                        pages = listOf(
                            listOf(
                                panel("黎明の尾根", "ハル", "雲の切れ間に……本当に浮かんでいる神殿が見える。", 0xFF34D399L, "ゴォォ…"),
                                panel("提灯の共鳴", "翡翠龍", "小さな灯よ、なぜ百年ぶりにこの峰を照らす？", 0xFFFFB830L, "キィィン!")
                            ),
                            listOf(
                                panel("滝の回廊", "ハル", "失われた地図の最後の欠片を探しに来ました。", 0xFF34D399L, "ザザァ…"),
                                panel("続く", "翡翠龍", "ならば翼に乗れ。風が目覚める前に渡ろう。", 0xFFFFB830L, "シュッ!")
                            )
                        )
                    )
                )
            ),

            // 4. Korean — Mystery
            Comic(
                id = "orig_midnight_detective_ko",
                title = "자정의 탐정",
                author = "김민서",
                description = "비 내리는 네온 골목, 사라진 회중시계의 단서를 쫓는 고독한 탐정의 미스터리 누아르.",
                category = ComicCategory.MYSTERY,
                languageCode = "ko",
                licenseLabel = "오리지널 · 무료",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_midnight_detective_1798790454336,
                accentColorHex = 0xFFFFB830L,
                secondaryColorHex = 0xFF312E81L,
                issueTag = "#03",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_midnight_detective_ko",
                        num = 1,
                        title = "빗속의 신호",
                        accent = 0xFFFFB830L,
                        pages = listOf(
                            listOf(
                                panel("종로 뒷골목 · 자정 00:14", "서진", "가로등 아래 젖은 신문지. 누군가 의도적으로 남겼다.", 0xFFFFB830L, "뚝뚝..."),
                                panel("돋보기의 빛", "서진", "잉크가 아직 마르지 않았어. 범인은 5분 거리 안에 있어!", 0xFFFF5D5DL, "번쩍!")
                            ),
                            listOf(
                                panel("네온 간판 아래", "의문의 그림자", "시계를 찾는다면 3층 창문을 올려다보세요, 탐정님.", 0xFF818CF8L, "스윽..."),
                                panel("다음 화 예고", "서진", "게임이 이제 진짜로 시작되는군.", 0xFFFFB830L, "철컥!")
                            )
                        )
                    )
                )
            ),

            // 5. Chinese — Adventure / Fantasy
            Comic(
                id = "orig_cloud_temple_zh",
                title = "云海青龙录",
                author = "林知远",
                description = "年轻旅人手持暖灯踏上翡翠山巅，唤醒守护天空古刹千年的青龙。",
                category = ComicCategory.ADVENTURE,
                languageCode = "zh",
                licenseLabel = "原创 · 免费阅读",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_jade_dragon_1798790453090,
                accentColorHex = 0xFF10B981L,
                secondaryColorHex = 0xFF1D4ED8L,
                issueTag = "#02",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_cloud_temple_zh",
                        num = 1,
                        title = "山巅初遇",
                        accent = 0xFF10B981L,
                        pages = listOf(
                            listOf(
                                panel("破晓云谷", "阿明", "师父说过，只要灯火不灭，浮空古寺就会现身。", 0xFF10B981L, "呼啸！"),
                                panel("龙影盘旋", "青龙", "千年来，你是第一个带着春风来叩门的人。", 0xFFFFB830L, "吟——")
                            ),
                            listOf(
                                panel("启程", "阿明", "请带我前往钟楼，星盘的时间不多了！", 0xFF10B981L, "唰！"),
                                panel("未完待续", "青龙", "抓紧了，云海之上的风可不温柔。", 0xFFFFB830L, "轰！")
                            )
                        )
                    )
                )
            ),

            // 6. Bengali — Comedy
            Comic(
                id = "orig_cat_cafe_bn",
                title = "বিল্লু ক্যাফের কাণ্ড",
                author = "সৌম্য রায়",
                description = "সকালের রোদেলা বেকারিতে রাঁধুনি টুপি পরা দুষ্টু বিড়াল প্যানকেক আর কফি নিয়ে কী কাণ্ড ঘটায় দেখুন!",
                category = ComicCategory.COMEDY,
                languageCode = "bn",
                licenseLabel = "মৌলিক · বিনামূল্যে",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_cat_cafe_chaos_1798790454065,
                accentColorHex = 0xFFFF6B6BL,
                secondaryColorHex = 0xFFF59E0BL,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_cat_cafe_bn",
                        num = 1,
                        title = "উড়ন্ত প্যানকেক!",
                        accent = 0xFFFF6B6BL,
                        pages = listOf(
                            listOf(
                                panel("রবিবার সকাল · বেকারি", "বিল্লু", "আজকের স্পেশাল প্যানকেক আমি একাই বানাবো — মায়াও!", 0xFFFF6B6BL, "ঝনঝন!"),
                                panel("রান্নাঘরের ঝড়", "ক্রেতা", "দাদা, আমার কফির কাপ শূন্যে ভাসছে কেন?!", 0xFFFFB830L, "ধপাস!")
                            ),
                            listOf(
                                panel("মজার সমাপ্তি", "বিল্লু", "সবকিছু একেবারে নিয়ন্ত্রণে! কেউ মধুটা ধরো!", 0xFFFF6B6BL, "হাসি!")
                            )
                        )
                    )
                )
            ),

            // 7. Tamil — Adventure
            Comic(
                id = "orig_jade_quest_ta",
                title = "மரகத நாகத்தின் பயணம்",
                author = "கார்த்திக் சுந்தரம்",
                description = "மேகங்களில் மிதக்கும் கோவிலையும் மரகத நாகத்தையும் தேடிப் புறப்படும் இளைஞனின் அற்புத சாகசக் கதை.",
                category = ComicCategory.ADVENTURE,
                languageCode = "ta",
                licenseLabel = "அசல் · இலவசம்",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_jade_dragon_1798790453090,
                accentColorHex = 0xFF14B8A6L,
                secondaryColorHex = 0xFF047857L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_jade_quest_ta",
                        num = 1,
                        title = "மிதக்கும் கோவில்",
                        accent = 0xFF14B8A6L,
                        pages = listOf(
                            listOf(
                                panel("விடியற்காலை மலை", "அருண்", "இந்த விளக்கின் ஒளி மேகக் கோவிலுக்கு வழி காட்டுகிறது!", 0xFF14B8A6L, "சலசல!"),
                                panel("நாகத்தின் வரவு", "மரகத நாகம்", "துணிச்சலான பயணி, உன் பயணம் இப்போது தொடங்குகிறது.", 0xFFFFB830L, "விஸ்!")
                            )
                        )
                    )
                )
            ),

            // 8. Telugu — Superhero
            Comic(
                id = "orig_sky_hero_te",
                title = "ఆకాశ రక్షకుడు",
                author = "వంశీ కృష్ణ",
                description = "భవిష్యత్ నగరాన్ని కాపాడేందుకు బంగారు శక్తితో ఆకాశంలోకి దూసుకెళ్లే సూపర్ హీరో సాహసాలు.",
                category = ComicCategory.SUPERHERO,
                languageCode = "te",
                licenseLabel = "అసలైనది · ఉచితం",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_sky_guardians_1798790454387,
                accentColorHex = 0xFFF59E0BL,
                secondaryColorHex = 0xFF0284C7L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_sky_hero_te",
                        num = 1,
                        title = "వెలుగుల వేగం",
                        accent = 0xFFF59E0BL,
                        pages = listOf(
                            listOf(
                                panel("సూర్యోదయ నగరం", "విక్రమ్", "మేఘాల వెనుక ప్రమాదం ఉంది — వెంటనే బయలుదేరాలి!", 0xFFF59E0BL, "జూమ్!"),
                                panel("రక్షణ కవచం", "విక్రమ్", "నగర ప్రజలంతా సురక్షితంగా ఉన్నారు. మిషన్ సక్సెస్!", 0xFF2ED3C6L, "భళా!")
                            )
                        )
                    )
                )
            ),

            // 9. Marathi — Comedy
            Comic(
                id = "orig_cat_cafe_mr",
                title = "बोक्याची बेकरी",
                author = "स्नेहा कुलकर्णी",
                description = "टोपी घातलेला खोडकर बोका सकाळच्या नाश्त्याच्या वेळेत बेकरीत भन्नाट गोंधळ घालतो!",
                category = ComicCategory.COMEDY,
                languageCode = "mr",
                licenseLabel = "मूळ कॉमिक · मोफत",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_cat_cafe_chaos_1798790454065,
                accentColorHex = 0xFFFB7185L,
                secondaryColorHex = 0xFFF97316L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_cat_cafe_mr",
                        num = 1,
                        title = "पॅनकेकचा धमाका",
                        accent = 0xFFFB7185L,
                        pages = listOf(
                            listOf(
                                panel("सकाळची गडबड", "बोक्या", "अरे वा! आज सगळे पॅनकेक हवेतच उडत आहेत!", 0xFFFB7185L, "धाड!"),
                                panel("हास्याचा स्फोट", "मालक", "अरे बोक्या, कॉफी तरी खाली उतरव!", 0xFFFFB830L, "हाहा!")
                            )
                        )
                    )
                )
            ),

            // 10. Spanish — Comedy / Adventure
            Comic(
                id = "orig_cat_cafe_es",
                title = "Caos en el Café Gatuno",
                author = "Lucía Herrera",
                description = "Un gato chef demasiado ambicioso intenta preparar cien panqueques en cinco minutos. ¡Prepárate para reír!",
                category = ComicCategory.COMEDY,
                languageCode = "es",
                licenseLabel = "Original · Gratis",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_cat_cafe_chaos_1798790454065,
                accentColorHex = 0xFFFF6B6BL,
                secondaryColorHex = 0xFFFFB830L,
                issueTag = "#04",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_cat_cafe_es",
                        num = 1,
                        title = "Lluvia de Panqueques",
                        accent = 0xFFFF6B6BL,
                        pages = listOf(
                            listOf(
                                panel("PANADERÍA SOL · 08:15 AM", "MICHI", "¡Miren esto! ¡Triple volteo sin manos!", 0xFFFF6B6BL, "¡ZAS!"),
                                panel("ALERTA DE CAFÉ", "SOFÍA", "¡Michi! ¡El jarabe está volando hacia el techo!", 0xFFFFB830L, "¡SPLASH!")
                            ),
                            listOf(
                                panel("HORA FELIZ", "MICHI", "Bueno... técnicamente nadie se quedó sin desayuno.", 0xFF2ED3C6L, "¡MIAU!")
                            )
                        )
                    )
                )
            ),

            // 11. French — Mystery
            Comic(
                id = "orig_midnight_detective_fr",
                title = "L'Enquête de Minuit",
                author = "Camille Laurent",
                description = "Sous la pluie battante et les néons anciens, un détective solitaire suit la piste d'un indice lumineux.",
                category = ComicCategory.MYSTERY,
                languageCode = "fr",
                licenseLabel = "Original · Gratuit",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_midnight_detective_1798790454336,
                accentColorHex = 0xFFFFB830L,
                secondaryColorHex = 0xFF4338CAL,
                issueTag = "#02",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_midnight_detective_fr",
                        num = 1,
                        title = "L'Allée des Lampes",
                        accent = 0xFFFFB830L,
                        pages = listOf(
                            listOf(
                                panel("RUE DES OMBRES · 23:58", "JULIEN", "Un journal froissé sous le réverbère... ce n'est pas un hasard.", 0xFFFFB830L, "PLIC..."),
                                panel("PREUVE BRILLANTE", "JULIEN", "Les lettres dorées ne s'effacent jamais sous la pluie.", 0xFFFF5D5DL, "CLIC!")
                            ),
                            listOf(
                                panel("À SUIVRE", "INCONNU", "Vous chauffez, détective. Regardez l'enseigne rouge.", 0xFF818CF8L, "CHUT...")
                            )
                        )
                    )
                )
            ),

            // 12. Arabic — Mystery / Fantasy (RTL UI!)
            Comic(
                id = "orig_midnight_detective_ar",
                title = "محقق منتصف الليل",
                author = "طارق المنصور",
                description = "في زقاق ممطر تضيئه مصابيح النيون، يتبع محقق غامض أثراً مضيئاً يقوده إلى سر المدينة العتيقة.",
                category = ComicCategory.MYSTERY,
                languageCode = "ar",
                licenseLabel = "أصلي · مجاني",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_midnight_detective_1798790454336,
                accentColorHex = 0xFFFFB830L,
                secondaryColorHex = 0xFF1E3A8AL,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_midnight_detective_ar",
                        num = 1,
                        title = "سر المصباح الذهبي",
                        accent = 0xFFFFB830L,
                        pages = listOf(
                            listOf(
                                panel("الحي القديم · منتصف الليل", "سامي", "تحت ضوء المصباح وجدت أثراً لا يظهر إلا عند المطر.", 0xFFFFB830L, "تك..."),
                                panel("اكتشاف مفاجئ", "سامي", "الرسالة تشير إلى المعبد العائم فوق السحاب!", 0xFF2ED3C6L, "وميض!")
                            ),
                            listOf(
                                panel("يتبع في الفصل القادم", "صوت غامض", "انتبه أيها المحقق، الظلال تراقبك.", 0xFFFF5D5DL, "همس...")
                            )
                        )
                    )
                )
            ),

            // Extra English Fantasy & Mystery & Comedy & Adventure entries for a rich library feel
            Comic(
                id = "orig_jade_dragon_en",
                title = "Jade Dragon & The Lantern",
                author = "Maya Lin & Studio CW",
                description = "A lone traveler carrying a glowing paper lantern awakens a spirit dragon beneath a floating mountain sanctuary.",
                category = ComicCategory.FANTASY,
                languageCode = "en",
                licenseLabel = "Original · CC BY-NC 4.0",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_jade_dragon_1798790453090,
                accentColorHex = 0xFF2ED3C6L,
                secondaryColorHex = 0xFF047857L,
                issueTag = "#01",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_jade_dragon_en",
                        num = 1,
                        title = "The Floating Shrine",
                        accent = 0xFF2ED3C6L,
                        pages = listOf(
                            listOf(
                                panel("EMERALD RIDGE · DAWN", "REN", "Every elder swore the sky temple only appears once a century.", 0xFF2ED3C6L, "RUSH!"),
                                panel("SPIRIT AWAKENING", "JADE", "Your lantern still remembers the oath of the valley.", 0xFFFFB830L, "SHIMMER!")
                            ),
                            listOf(
                                panel("ABOVE THE FALLS", "REN", "The seal is cracking. Will you carry me to the upper gate?", 0xFF2ED3C6L, "WHOOSH!"),
                                panel("TO BE CONTINUED", "JADE", "Hold the flame steady — we fly into the dawn.", 0xFFFFB830L, "ROAR!")
                            )
                        )
                    )
                )
            ),

            Comic(
                id = "orig_midnight_noir_en",
                title = "Rain & Neon Noir",
                author = "Devon Brooks",
                description = "A sharp-eyed investigator prowls the midnight alleys tracing a missing heirloom watch through glowing reflections.",
                category = ComicCategory.MYSTERY,
                languageCode = "en",
                licenseLabel = "Original · CC BY-NC 4.0",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_midnight_detective_1798790454336,
                accentColorHex = 0xFFFFB830L,
                secondaryColorHex = 0xFF1E1B4BL,
                issueTag = "#05",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_midnight_noir_en",
                        num = 1,
                        title = "Clue Under Lamp 9",
                        accent = 0xFFFFB830L,
                        pages = listOf(
                            listOf(
                                panel("DOWNTOWN · 00:42 AM", "VANCE", "A folded newspaper in the storm drain? Nobody drops evidence that neatly.", 0xFFFFB830L, "DRIP..."),
                                panel("AMBER MAGNIFIER", "VANCE", "Micro-etched coordinates pointing straight to the rooftop diner.", 0xFFFF5D5DL, "GLEAM!")
                            ),
                            listOf(
                                panel("NEXT: THE CLOCKMAKER", "SHADOW", "You're faster than the last detective, Vance.", 0xFF818CF8L, "FOOTSTEPS")
                            )
                        )
                    )
                )
            ),

            Comic(
                id = "orig_cat_cafe_en",
                title = "Whiskers & Pancakes",
                author = "Nora Patel",
                description = "When the bakery's calico cat sneaks on a tiny chef hat before opening rush, gravity politely takes the morning off.",
                category = ComicCategory.COMEDY,
                languageCode = "en",
                licenseLabel = "Original · CC BY-NC 4.0",
                sourceType = ComicSourceType.ORIGINAL_LOCAL,
                coverResId = R.drawable.img_cover_cat_cafe_chaos_1798790454065,
                accentColorHex = 0xFFFF5D5DL,
                secondaryColorHex = 0xFFFFB830L,
                issueTag = "#02",
                year = "2026",
                chapters = listOf(
                    buildChapter(
                        comicId = "orig_cat_cafe_en",
                        num = 1,
                        title = "Syrup Storm",
                        accent = 0xFFFF5D5DL,
                        pages = listOf(
                            listOf(
                                panel("SUNBEAM BAKERY · 07:59 AM", "MOCHI", "Flipping twelve pancakes at once? Easy paws!", 0xFFFF5D5DL, "WHOA!"),
                                panel("MAXIMUM CHAOS", "CUSTOMER", "Excuse me, my latte just achieved low Earth orbit!", 0xFFFFB830L, "SPLASH!")
                            ),
                            listOf(
                                panel("FIVE STARS?", "MOCHI", "Catch them on a plate — that's called tableside service!", 0xFF2ED3C6L, "PURR!")
                            )
                        )
                    )
                )
            )
        )
    }

    fun findById(id: String): Comic? = comics.firstOrNull { it.id == id }
}
