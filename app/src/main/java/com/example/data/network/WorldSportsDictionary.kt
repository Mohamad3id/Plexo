package com.example.data.network

import java.text.Normalizer
import java.util.Locale

internal object WorldSportsDictionary {

    val leagueArabicMap: Map<String, String> = mapOf(
        // Arab & Regional Tournaments
        "saudi pro league" to "دوري روشن السعودي",
        "saudi arabian pro league" to "دوري روشن السعودي",
        "roshn saudi league" to "دوري روشن السعودي",
        "saudi king's cup" to "كأس خادم الحرمين الشريفين",
        "king's cup" to "كأس خادم الحرمين الشريفين",
        "ksa.1" to "دوري روشن السعودي",
        "egyptian premier league" to "الدوري المصري الممتاز",
        "egypt cup" to "كأس مصر",
        "egy.1" to "الدوري المصري الممتاز",
        "uae pro league" to "دوري أدنوك الإماراتي",
        "adnoc pro league" to "دوري أدنوك الإماراتي",
        "qatar stars league" to "دوري نجوم قطر",
        "botola pro" to "البطولة المغربية الاحترافية",
        "tunisian ligue professionnelle 1" to "الرابطة التونسية المحترفة",
        "algerian ligue 1" to "الرابطة الجزائرية المحترفة الأولى",
        "afc champions league" to "دوري أبطال آسيا",
        "afc champions league elite" to "دوري أبطال آسيا للنخبة",
        "afc champions league two" to "دوري أبطال آسيا 2",
        "afc asian cup" to "كأس آسيا",
        "afc.cl" to "دوري أبطال آسيا للنخبة",
        "afc.champions" to "دوري أبطال آسيا للنخبة",
        "afc.cup" to "دوري أبطال آسيا 2",
        "caf champions league" to "دوري أبطال أفريقيا",
        "caf confederation cup" to "كأس الكونفدرالية الأفريقية",
        "africa cup of nations" to "كأس أمم أفريقيا",
        "caf.cl" to "دوري أبطال أفريقيا",
        "caf.champions" to "دوري أبطال أفريقيا",
        "caf.confed" to "كأس الكونفدرالية الأفريقية",
        "arab club champions cup" to "كأس العرب للأندية",
        "gulf cup" to "كأس الخليج العربي",
        // European & Global Football Tournaments
        "uefa champions league" to "دوري أبطال أوروبا",
        "uefa.champions" to "دوري أبطال أوروبا",
        "uefa europa league" to "الدوري الأوروبي",
        "uefa.europa" to "الدوري الأوروبي",
        "uefa conference league" to "دوري المؤتمر الأوروبي",
        "uefa europa conference league" to "دوري المؤتمر الأوروبي",
        "uefa.europa.conf" to "دوري المؤتمر الأوروبي",
        "uefa nations league" to "دوري الأمم الأوروبية",
        "uefa.nations" to "دوري الأمم الأوروبية",
        "uefa super cup" to "كأس السوبر الأوروبي",
        "uefa european championship" to "بطولة أمم أوروبا (يورو)",
        "english premier league" to "الدوري الإنجليزي الممتاز",
        "premier league" to "الدوري الإنجليزي الممتاز",
        "eng.1" to "الدوري الإنجليزي الممتاز",
        "fa cup" to "كأس الاتحاد الإنجليزي",
        "english fa cup" to "كأس الاتحاد الإنجليزي",
        "eng.fa" to "كأس الاتحاد الإنجليزي",
        "efl cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "carabao cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "english carabao cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "eng.league_cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "spanish laliga" to "الدوري الإسباني",
        "laliga" to "الدوري الإسباني",
        "esp.1" to "الدوري الإسباني",
        "copa del rey" to "كأس ملك إسبانيا",
        "spanish copa del rey" to "كأس ملك إسبانيا",
        "esp.copa_del_rey" to "كأس ملك إسبانيا",
        "italian serie a" to "الدوري الإيطالي",
        "serie a" to "الدوري الإيطالي",
        "ita.1" to "الدوري الإيطالي",
        "coppa italia" to "كأس إيطاليا",
        "italian coppa italia" to "كأس إيطاليا",
        "ita.coppa_italia" to "كأس إيطاليا",
        "german bundesliga" to "الدوري الألماني",
        "bundesliga" to "الدوري الألماني",
        "ger.1" to "الدوري الألماني",
        "dfb-pokal" to "كأس ألمانيا",
        "french ligue 1" to "الدوري الفرنسي",
        "ligue 1" to "الدوري الفرنسي",
        "fra.1" to "الدوري الفرنسي",
        "coupe de france" to "كأس فرنسا",
        "turkish super lig" to "الدوري التركي الممتاز",
        "turkish süper lig" to "الدوري التركي الممتاز",
        "super lig" to "الدوري التركي الممتاز",
        "tur.1" to "الدوري التركي الممتاز",
        "portuguese primera liga" to "الدوري البرتغالي الممتاز",
        "liga portugal" to "الدوري البرتغالي الممتاز",
        "primeira liga" to "الدوري البرتغالي الممتاز",
        "por.1" to "الدوري البرتغالي الممتاز",
        "dutch eredivisie" to "الدوري الهولندي الممتاز",
        "eredivisie" to "الدوري الهولندي الممتاز",
        "ned.1" to "الدوري الهولندي الممتاز",
        "mls" to "الدوري الأمريكي MLS",
        "usa.1" to "الدوري الأمريكي MLS",
        "fifa world cup" to "كأس العالم FIFA",
        "fifa club world cup" to "كأس العالم للأندية",
        "fifa.cwc" to "كأس العالم للأندية",
        "fifa intercontinental cup" to "كأس القارات للأندية",
        "fifa.intercontinental_cup" to "كأس القارات للأندية",
        "fifa.world" to "كأس العالم FIFA",
        "all" to "مباريات عالمية مباشرة",
        "copa america" to "كوبا أمريكا",
        "copa libertadores" to "كوبا ليبرتادوريس",
        "international friendly" to "مباريات دولية ودية",
        // Basketball, Motorsport, Tennis, Combat
        "nba" to "دوري كرة السلة NBA",
        "nba playoffs" to "بلاي أوف دوري NBA",
        "euroleague" to "الدوري الأوروبي لكرة السلة",
        "f1" to "بطولة العالم للفورمولا 1",
        "formula 1" to "بطولة العالم للفورمولا 1",
        "atp" to "بطولة التنس العالمية ATP",
        "atp tour" to "جولة التنس العالمية ATP",
        "wta" to "بطولة التنس العالمية WTA",
        "wimbledon" to "بطولة ويمبلدون للتنس",
        "roland garros" to "بطولة رولان غاروس للتنس",
        "us open" to "بطولة أمريكا المفتوحة للتنس",
        "ufc" to "بطولة القتال UFC",
    )

    val teamArabicMap: Map<String, String> = mapOf(
        // Saudi Pro League
        "al hilal" to "الهلال السعودي",
        "al-hilal" to "الهلال السعودي",
        "al hilal sfc" to "الهلال السعودي",
        "al hilal saudi" to "الهلال السعودي",
        "al nassr" to "النصر السعودي",
        "al-nassr" to "النصر السعودي",
        "al nassr fc" to "النصر السعودي",
        "al ittihad" to "الاتحاد السعودي",
        "al-ittihad" to "الاتحاد السعودي",
        "al ittihad jeddah" to "الاتحاد السعودي",
        "al ahli" to "الأهلي السعودي",
        "al-ahli" to "الأهلي السعودي",
        "al ahli saudi" to "الأهلي السعودي",
        "al shabab" to "الشباب السعودي",
        "al ettifaq" to "الاتفاق السعودي",
        "al taawoun" to "التعاون السعودي",
        "al-taawoun" to "التعاون السعودي",
        "al taawon" to "التعاون السعودي",
        "al fateh" to "الفتح السعودي",
        "al qadsiah" to "القادسية السعودي",
        "al qadisiyah" to "القادسية السعودي",
        "al qadisiya" to "القادسية السعودي",
        "al fayha" to "الفيحاء السعودي",
        "al feiha" to "الفيحاء السعودي",
        "al raed" to "الرائد السعودي",
        "al khaleej" to "الخليج السعودي",
        "damac" to "ضمك السعودي",
        "al riyadh" to "الرياض السعودي",
        "al okhdood" to "الأخدود السعودي",
        "al akhdoud" to "الأخدود السعودي",
        "al orobah" to "العروبة السعودي",
        "al kholood" to "الخلود السعودي",
        "al wehda" to "الوحدة السعودي",
        "al hazem" to "الحزم السعودي",
        "abha" to "أبها السعودي",
        "al tai" to "الطائي السعودي",
        "neom" to "نيوم السعودي",
        "neom sc" to "نيوم السعودي",
        "al diriyah" to "الدرعية السعودي",
        "al najma" to "النجمة السعودي",
        "al bukayriyah" to "البكيرية السعودي",
        "al adalah" to "العدالة السعودي",
        "al jabalain" to "الجبلين السعودي",
        // Gulf & Arab Asia Clubs
        "al ain" to "العين الإماراتي",
        "shabab al ahli" to "شباب الأهلي الإماراتي",
        "al wasl" to "الوصل الإماراتي",
        "al jazira" to "الجزيرة الإماراتي",
        "sharjah" to "الشارقة الإماراتي",
        "al wahda" to "الوحدة الإماراتي",
        "al nasr dubai" to "النصر الإماراتي",
        "al sadd" to "السد القطري",
        "al duhail" to "الدحيل القطري",
        "al gharafa" to "الغرافة القطري",
        "al rayyan" to "الريان القطري",
        "al wakrah" to "الوكرة القطري",
        "al arabi" to "العربي القطري",
        "persepolis" to "بيرسيبوليس الإيراني",
        "esteghlal" to "استقلال طهران",
        "sepahan" to "سباهان أصفهان",
        "al shorta" to "الشرطة العراقي",
        "al quwa al jawiya" to "القوة الجوية العراقي",
        "al zawraa" to "الزوراء العراقي",
        "al faisaly" to "الفيصلي الأردني",
        "al wehdat" to "الوحدات الأردني",
        "al hussein irbid" to "الحسين إربد الأردني",
        "pakhtakor" to "باختاكور الأوزبكي",
        "kawasaki frontale" to "كاواساكي فرونتال",
        "yokohama f. marinos" to "يوكوهاما مارينوس",
        "vissel kobe" to "فيسيل كوبي",
        "ulsan hd" to "أولسان هيونداي",
        "gwangju" to "غوانغجو",
        "shanghai port" to "شنغهاي بورت",
        // Egyptian & North African Clubs
        "al ahly" to "الأهلي المصري",
        "al ahly sc" to "الأهلي المصري",
        "al ahly cairo" to "الأهلي المصري",
        "zamalek" to "الزمالك",
        "el zamalek" to "الزمالك",
        "zamalek sc" to "الزمالك",
        "pyramids" to "بيراميدز",
        "pyramids fc" to "بيراميدز",
        "ismaily" to "الإسماعيلي",
        "al masry" to "المصري البورسعيدي",
        "el masry" to "المصري البورسعيدي",
        "al ittihad alexandria" to "الاتحاد السكندري",
        "ceramica cleopatra" to "سيراميكا كليوباترا",
        "modern sport" to "مودرن سبورت",
        "future fc" to "مودرن سبورت",
        "smouha" to "سموحة",
        "enppi" to "إنبي",
        "zed fc" to "زد إف سي",
        "national bank" to "البنك الأهلي المصري",
        "tala'ea el gaish" to "طلائع الجيش",
        "pharco" to "فاركو",
        "el gouna" to "الجونة",
        "petrojet" to "بتروجيت",
        "haras el hodoud" to "حرس الحدود",
        "ghazl el mahalla" to "غزل المحلة",
        "wydad" to "الوداد المغربي",
        "wydad casablanca" to "الوداد المغربي",
        "raja casablanca" to "الرجاء المغربي",
        "raja" to "الرجاء المغربي",
        "as far" to "الجيش الملكي المغربي",
        "far rabat" to "الجيش الملكي المغربي",
        "rs berkane" to "نهضة بركان المغربي",
        "fath union sport" to "الفتح الرباطي",
        "esperance" to "الترجي التونسي",
        "esperance sportive de tunis" to "الترجي التونسي",
        "es tunis" to "الترجي التونسي",
        "etoile du sahel" to "النجم الساحلي",
        "club africain" to "النادي الإفريقي",
        "cs sfaxien" to "النادي الصفاقسي",
        "us monastir" to "الاتحاد المنستيري",
        "cr belouizdad" to "شباب بلوزداد",
        "mc alger" to "مولودية الجزائر",
        "usm alger" to "اتحاد العاصمة",
        "js kabylie" to "شبيبة القبائل",
        "es setif" to "وفاق سطيف",
        "mamelodi sundowns" to "ماميلودي صن داونز",
        "orlando pirates" to "أورلاندو بايرتس",
        "tp mazembe" to "تي بي مازيمبي",
        "simba sc" to "سيمبا التنزاني",
        "young africans" to "يانغ أفريكانز",
        "al merrikh" to "المريخ السوداني",
        "al hilal omdurman" to "الهلال السوداني",
        // English Premier League
        "manchester city" to "مانشستر سيتي",
        "man city" to "مانشستر سيتي",
        "arsenal" to "آرسنال",
        "liverpool" to "ليفربول",
        "aston villa" to "أستون فيلا",
        "tottenham" to "توتنهام هوتسبير",
        "tottenham hotspur" to "توتنهام هوتسبير",
        "spurs" to "توتنهام هوتسبير",
        "chelsea" to "تشيلسي",
        "newcastle" to "نيوكاسل يونايتد",
        "newcastle united" to "نيوكاسل يونايتد",
        "manchester united" to "مانشستر يونايتد",
        "man united" to "مانشستر يونايتد",
        "man utd" to "مانشستر يونايتد",
        "west ham" to "وست هام يونايتد",
        "west ham united" to "وست هام يونايتد",
        "crystal palace" to "كريستال بالاس",
        "brighton" to "برايتون",
        "brighton & hove albion" to "برايتون",
        "brighton and hove albion" to "برايتون",
        "bournemouth" to "بورنموث",
        "afc bournemouth" to "بورنموث",
        "fulham" to "فولهام",
        "wolves" to "وولفرهامبتون",
        "wolverhampton" to "وولفرهامبتون",
        "wolverhampton wanderers" to "وولفرهامبتون",
        "everton" to "إيفرتون",
        "brentford" to "برينتفورد",
        "nottingham forest" to "نوتنغهام فورست",
        "nott'm forest" to "نوتنغهام فورست",
        "nottm forest" to "نوتنغهام فورست",
        "leicester" to "ليستر سيتي",
        "leicester city" to "ليستر سيتي",
        "ipswich" to "إيبسويتش تاون",
        "ipswich town" to "إيبسويتش تاون",
        "southampton" to "ساوثهامبتون",
        "leeds united" to "ليدز يونايتد",
        "leeds" to "ليدز يونايتد",
        "burnley" to "بيرنلي",
        "sunderland" to "سندرلاند",
        "sheffield united" to "شيفيلد يونايتد",
        // Spanish La Liga
        "real madrid" to "ريال مدريد",
        "barcelona" to "برشلونة",
        "fc barcelona" to "برشلونة",
        "atletico madrid" to "أتلتيكو مدريد",
        "atlético madrid" to "أتلتيكو مدريد",
        "atletico de madrid" to "أتلتيكو مدريد",
        "girona" to "جيرونا",
        "athletic club" to "أتلتيك بلباو",
        "athletic bilbao" to "أتلتيك بلباو",
        "real sociedad" to "ريال سوسيداد",
        "real betis" to "ريال بيتيس",
        "real betis balompie" to "ريال بيتيس",
        "villarreal" to "فياريال",
        "valencia" to "فالنسيا",
        "sevilla" to "إشبيلية",
        "osasuna" to "أوساسونا",
        "celta vigo" to "سيلتا فيغو",
        "mallorca" to "ريال مايوركا",
        "rcd mallorca" to "ريال مايوركا",
        "getafe" to "خيتافي",
        "rayo vallecano" to "رايو فاليكانو",
        "alaves" to "ديبورتيفو ألافيس",
        "deportivo alaves" to "ديبورتيفو ألافيس",
        "las palmas" to "لاس بالماس",
        "espanyol" to "إسبانيول",
        "rcd espanyol" to "إسبانيول",
        "leganes" to "ليغانيس",
        "real valladolid" to "بلد الوليد",
        "real oviedo" to "ريال أوفييدو",
        "elche" to "إلتشي",
        "levante" to "ليفانتي",
        // Italian Serie A
        "inter milan" to "إنتر ميلان",
        "inter" to "إنتر ميلان",
        "internazionale" to "إنتر ميلان",
        "fc internazionale milano" to "إنتر ميلان",
        "ac milan" to "ميلان",
        "milan" to "ميلان",
        "juventus" to "يوفنتوس",
        "atalanta" to "أتالانتا",
        "bologna" to "بولونيا",
        "as roma" to "روما",
        "roma" to "روما",
        "lazio" to "لاتسيو",
        "fiorentina" to "فيورنتينا",
        "napoli" to "نابولي",
        "ssc napoli" to "نابولي",
        "torino" to "تورينو",
        "genoa" to "جنوى",
        "monza" to "مونزا",
        "udinese" to "أودينيزي",
        "cagliari" to "كالياري",
        "parma" to "بارما",
        "como" to "كومو",
        "empoli" to "إمبولي",
        "lecce" to "ليتشي",
        "venezia" to "فينيزيا",
        "hellas verona" to "هيلاس فيرونا",
        "verona" to "هيلاس فيرونا",
        "sassuolo" to "ساسولو",
        "pisa" to "بيزا",
        // German Bundesliga
        "bayern munich" to "بايرن ميونخ",
        "bayern münchen" to "بايرن ميونخ",
        "fc bayern munich" to "بايرن ميونخ",
        "fc bayern münchen" to "بايرن ميونخ",
        "bayern" to "بايرن ميونخ",
        "bayer leverkusen" to "باير ليفركوزن",
        "bayer 04 leverkusen" to "باير ليفركوزن",
        "leverkusen" to "باير ليفركوزن",
        "vfb stuttgart" to "شتوتغارت",
        "stuttgart" to "شتوتغارت",
        "rb leipzig" to "آر بي لايبزيغ",
        "leipzig" to "آر بي لايبزيغ",
        "borussia dortmund" to "بوروسيا دورتموند",
        "dortmund" to "بوروسيا دورتموند",
        "eintracht frankfurt" to "آينتراخت فرانكفورت",
        "frankfurt" to "آينتراخت فرانكفورت",
        "tsg hoffenheim" to "هوفنهايم",
        "hoffenheim" to "هوفنهايم",
        "fc heidenheim" to "هايدنهايم",
        "heidenheim" to "هايدنهايم",
        "werder bremen" to "فيردر بريمن",
        "sc freiburg" to "فرايبورغ",
        "freiburg" to "فرايبورغ",
        "fc augsburg" to "أوغسبورغ",
        "augsburg" to "أوغسبورغ",
        "vfl wolfsburg" to "فولفسبورغ",
        "wolfsburg" to "فولفسبورغ",
        "mainz" to "ماينتس 05",
        "mainz 05" to "ماينتس 05",
        "1. fsv mainz 05" to "ماينتس 05",
        "borussia mönchengladbach" to "بوروسيا مونشنغلادباخ",
        "borussia monchengladbach" to "بوروسيا مونشنغلادباخ",
        "monchengladbach" to "بوروسيا مونشنغلادباخ",
        "union berlin" to "يونيون برلين",
        "bochum" to "بوخوم",
        "st. pauli" to "سانت باولي",
        "fc st. pauli" to "سانت باولي",
        "holstein kiel" to "هولشتاين كيل",
        "hamburg" to "هامبورغ",
        "hamburger sv" to "هامبورغ",
        "1. fc köln" to "كولن",
        "koln" to "كولن",
        // French Ligue 1
        "paris saint-germain" to "باريس سان جيرمان",
        "paris saint germain" to "باريس سان جيرمان",
        "psg" to "باريس سان جيرمان",
        "monaco" to "موناكو",
        "as monaco" to "موناكو",
        "stade brestois" to "بريست",
        "brest" to "بريست",
        "lille" to "ليل",
        "losc lille" to "ليل",
        "nice" to "نيس",
        "ogc nice" to "نيس",
        "lyon" to "أولمبيك ليون",
        "olympique lyonnais" to "أولمبيك ليون",
        "lens" to "لانس",
        "rc lens" to "لانس",
        "marseille" to "أولمبيك مارسيليا",
        "olympique marseille" to "أولمبيك مارسيليا",
        "olympique de marseille" to "أولمبيك مارسيليا",
        "reims" to "ريمس",
        "rennes" to "رين",
        "stade rennais" to "رين",
        "toulouse" to "تولوز",
        "strasbourg" to "ستراسبورغ",
        "montpellier" to "مونبلييه",
        "nantes" to "نانت",
        "le havre" to "لوهافر",
        "auxerre" to "أوكسير",
        "angers" to "أنغيه",
        "saint-etienne" to "سانت إتيان",
        "lorient" to "لوريان",
        // Other UCL / Americas / Notable Clubs
        "benfica" to "بنفيكا",
        "sl benfica" to "بنفيكا",
        "porto" to "بورتو",
        "fc porto" to "بورتو",
        "sporting cp" to "سبورتينغ لشبونة",
        "sporting lisbon" to "سبورتينغ لشبونة",
        "psv" to "آيندهوفن",
        "psv eindhoven" to "آيندهوفن",
        "feyenoord" to "فينورد",
        "ajax" to "أياكس أمستردام",
        "celtic" to "سيلتك",
        "rangers" to "رينجرز",
        "club brugge" to "كلوب بروج",
        "galatasaray" to "غلطة سراي",
        "fenerbahce" to "فنربخشة",
        "fenerbahçe" to "فنربخشة",
        "besiktas" to "بشكتاش",
        "beşiktaş" to "بشكتاش",
        "trabzonspor" to "طرابزون سبور",
        "istanbul basaksehir" to "إسطنبول باشاك شهير",
        "samsunspor" to "سامسون سبور",
        "sporting braga" to "سبورتينغ براغا",
        "braga" to "سبورتينغ براغا",
        "az alkmaar" to "ألكمار",
        "fc twente" to "تفينتي",
        "twente" to "تفينتي",
        "fc utrecht" to "أوتريخت",
        "utrecht" to "أوتريخت",
        "shakhtar donetsk" to "شاختار دونيتسك",
        "red bull salzburg" to "ريد بول سالزبورغ",
        "sturm graz" to "شتورم غراتس",
        "sparta prague" to "سبارتا براغ",
        "slavia prague" to "سلافيا براغ",
        "dinamo zagreb" to "دينامو زغرب",
        "red star belgrade" to "النجم الأحمر",
        "young boys" to "يانغ بويز",
        "slovan bratislava" to "سلوفان براتيسلافا",
        "bodø/glimt" to "بودو غليمت",
        "bodo/glimt" to "بودو غليمت",
        "inter miami" to "إنتر ميامي",
        "inter miami cf" to "إنتر ميامي",
        "la galaxy" to "لوس أنجلوس غالاكسي",
        "lafc" to "لوس أنجلوس إف سي",
        "boca juniors" to "بوكا جونيورز",
        "river plate" to "ريفر بليت",
        "flamengo" to "فلامنغو",
        "palmeiras" to "بالميراس",
        "botafogo" to "بوتافوغو",
        // National Teams
        "saudi arabia" to "منتخب السعودية",
        "egypt" to "منتخب مصر",
        "morocco" to "منتخب المغرب",
        "iraq" to "منتخب العراق",
        "jordan" to "منتخب الأردن",
        "qatar" to "منتخب قطر",
        "uae" to "منتخب الإمارات",
        "united arab emirates" to "منتخب الإمارات",
        "tunisia" to "منتخب تونس",
        "algeria" to "منتخب الجزائر",
        "oman" to "منتخب عُمان",
        "bahrain" to "منتخب البحرين",
        "kuwait" to "منتخب الكويت",
        "palestine" to "منتخب فلسطين",
        "syria" to "منتخب سوريا",
        "lebanon" to "منتخب لبنان",
        "france" to "منتخب فرنسا",
        "spain" to "منتخب إسبانيا",
        "brazil" to "منتخب البرازيل",
        "argentina" to "منتخب الأرجنتين",
        "england" to "منتخب إنجلترا",
        "germany" to "منتخب ألمانيا",
        "portugal" to "منتخب البرتغال",
        "italy" to "منتخب إيطاليا",
        "netherlands" to "منتخب هولندا",
        "belgium" to "منتخب بلجيكا",
        "croatia" to "منتخب كرواتيا",
        "uruguay" to "منتخب أوروغواي",
        "colombia" to "منتخب كولومبيا",
        "united states" to "منتخب أمريكا",
        "usa" to "منتخب أمريكا",
        "japan" to "منتخب اليابان",
        "south korea" to "منتخب كوريا الجنوبية",
        // All 30 NBA Franchises
        "lakers" to "لوس أنجلوس ليكرز",
        "la lakers" to "لوس أنجلوس ليكرز",
        "los angeles lakers" to "لوس أنجلوس ليكرز",
        "clippers" to "لوس أنجلوس كليبرز",
        "la clippers" to "لوس أنجلوس كليبرز",
        "celtics" to "بوسطن سيلتكس",
        "boston celtics" to "بوسطن سيلتكس",
        "warriors" to "غولدن ستايت ووريورز",
        "golden state warriors" to "غولدن ستايت ووريورز",
        "bucks" to "ميلووكي باكس",
        "milwaukee bucks" to "ميلووكي باكس",
        "nuggets" to "دنفر ناغتس",
        "denver nuggets" to "دنفر ناغتس",
        "heat" to "ميامي هيت",
        "miami heat" to "ميامي هيت",
        "knicks" to "نيويورك نيكس",
        "new york knicks" to "نيويورك نيكس",
        "mavericks" to "دالاس مافريكس",
        "dallas mavericks" to "دالاس مافريكس",
        "suns" to "فينيكس صنز",
        "phoenix suns" to "فينيكس صنز",
        "76ers" to "فيلادلفيا سيفنتي سيكسرز",
        "philadelphia 76ers" to "فيلادلفيا سيفنتي سيكسرز",
        "sixers" to "فيلادلفيا سيفنتي سيكسرز",
        "thunder" to "أوكلاهوما سيتي ثاندر",
        "oklahoma city thunder" to "أوكلاهوما سيتي ثاندر",
        "timberwolves" to "مينيسوتا تمبروولفز",
        "minnesota timberwolves" to "مينيسوتا تمبروولفز",
        "cavaliers" to "كليفلاند كافالييرز",
        "cleveland cavaliers" to "كليفلاند كافالييرز",
        "cavs" to "كليفلاند كافالييرز",
        "pacers" to "إنديانا بيسرز",
        "indiana pacers" to "إنديانا بيسرز",
        "magic" to "أورلاندو ماجيك",
        "orlando magic" to "أورلاندو ماجيك",
        "rockets" to "هيوستن روكتس",
        "houston rockets" to "هيوستن روكتس",
        "grizzlies" to "ميمفيس غريزليز",
        "memphis grizzlies" to "ميمفيس غريزليز",
        "san antonio spurs" to "سان أنطونيو سبيرز",
        "kings" to "سكرامنتو كينغز",
        "sacramento kings" to "سكرامنتو كينغز",
        "pelicans" to "نيو أورليانز بيليكانز",
        "new orleans pelicans" to "نيو أورليانز بيليكانز",
        "bulls" to "شيكاغو بولز",
        "chicago bulls" to "شيكاغو بولز",
        "hawks" to "أتلانتا هوكس",
        "atlanta hawks" to "أتلانتا هوكس",
        "nets" to "بروكلين نتس",
        "brooklyn nets" to "بروكلين نتس",
        "raptors" to "تورونتو رابتورز",
        "toronto raptors" to "تورونتو رابتورز",
        "pistons" to "ديترويت بيستونز",
        "detroit pistons" to "ديترويت بيستونز",
        "hornets" to "شارلوت هورنتس",
        "charlotte hornets" to "شارلوت هورنتس",
        "wizards" to "واشنطن ويزاردز",
        "washington wizards" to "واشنطن ويزاردز",
        "jazz" to "يوتا جاز",
        "utah jazz" to "يوتا جاز",
        "trail blazers" to "بورتلاند تريل بليزرز",
        "portland trail blazers" to "بورتلاند تريل بليزرز",
        "blazers" to "بورتلاند تريل بليزرز",
    )

    // Verified official NBA ESPN CDN abbreviations + major verified European ESPN soccer IDs for instant offline/RSS crest fallback
    private val verifiedNbaAbbrMap: Map<String, String> = mapOf(
        "los angeles lakers" to "lal", "lakers" to "lal", "la lakers" to "lal",
        "los angeles clippers" to "lac", "clippers" to "lac", "la clippers" to "lac",
        "boston celtics" to "bos", "celtics" to "bos",
        "golden state warriors" to "gsw", "warriors" to "gsw",
        "milwaukee bucks" to "mil", "bucks" to "mil",
        "denver nuggets" to "den", "nuggets" to "den",
        "miami heat" to "mia", "heat" to "mia",
        "new york knicks" to "nyk", "knicks" to "nyk",
        "dallas mavericks" to "dal", "mavericks" to "dal",
        "phoenix suns" to "phx", "suns" to "phx",
        "philadelphia 76ers" to "phi", "76ers" to "phi", "sixers" to "phi",
        "oklahoma city thunder" to "okc", "thunder" to "okc",
        "minnesota timberwolves" to "min", "timberwolves" to "min",
        "cleveland cavaliers" to "cle", "cavaliers" to "cle", "cavs" to "cle",
        "indiana pacers" to "ind", "pacers" to "ind",
        "orlando magic" to "orl", "magic" to "orl",
        "houston rockets" to "hou", "rockets" to "hou",
        "memphis grizzlies" to "mem", "grizzlies" to "mem",
        "san antonio spurs" to "sas",
        "sacramento kings" to "sac", "kings" to "sac",
        "new orleans pelicans" to "nop", "pelicans" to "nop",
        "chicago bulls" to "chi", "bulls" to "chi",
        "atlanta hawks" to "atl", "hawks" to "atl",
        "brooklyn nets" to "bkn", "nets" to "bkn",
        "toronto raptors" to "tor", "raptors" to "tor",
        "detroit pistons" to "det", "pistons" to "det",
        "charlotte hornets" to "cha", "hornets" to "cha",
        "washington wizards" to "was", "wizards" to "was",
        "utah jazz" to "uta", "jazz" to "uta",
        "portland trail blazers" to "por", "trail blazers" to "por", "blazers" to "por",
    )

    private val verifiedSoccerEspnIds: Map<String, String> = mapOf(
        "real madrid" to "86",
        "barcelona" to "83",
        "atletico madrid" to "1068",
        "sevilla" to "243",
        "valencia" to "94",
        "villarreal" to "102",
        "real sociedad" to "89",
        "athletic club" to "93",
        "athletic bilbao" to "93",
        "real betis" to "244",
        "manchester city" to "382",
        "manchester united" to "360",
        "arsenal" to "359",
        "liverpool" to "364",
        "chelsea" to "363",
        "tottenham" to "367",
        "tottenham hotspur" to "367",
        "newcastle united" to "361",
        "newcastle" to "361",
        "aston villa" to "362",
        "west ham united" to "371",
        "west ham" to "371",
        "brighton" to "331",
        "everton" to "368",
        "bayern munich" to "132",
        "bayern" to "132",
        "borussia dortmund" to "124",
        "dortmund" to "124",
        "bayer leverkusen" to "131",
        "rb leipzig" to "11420",
        "paris saint germain" to "160",
        "psg" to "160",
        "olympique marseille" to "176",
        "marseille" to "176",
        "olympique lyonnais" to "167",
        "lyon" to "167",
        "as monaco" to "174",
        "monaco" to "174",
        "juventus" to "111",
        "inter milan" to "110",
        "inter" to "110",
        "ac milan" to "103",
        "milan" to "103",
        "napoli" to "114",
        "as roma" to "104",
        "roma" to "104",
        "lazio" to "112",
        "atalanta" to "105",
        "benfica" to "1929",
        "fc porto" to "437",
        "porto" to "437",
        "ajax" to "139",
        "galatasaray" to "432",
        "fenerbahce" to "436",
        "sporting cp" to "2250",
        "sporting lisbon" to "2250",
        "psv eindhoven" to "148",
        "psv" to "148",
        "feyenoord" to "142",
        "celtic" to "256",
        "rangers" to "257",
        "crystal palace" to "384",
        "fulham" to "370",
        "wolves" to "380",
        "wolverhampton wanderers" to "380",
        "brentford" to "337",
        "nottingham forest" to "393",
        "bournemouth" to "349",
        "leicester city" to "375",
        "girona" to "9812",
        "celta vigo" to "85",
        "osasuna" to "97",
        "fiorentina" to "109",
        "bologna" to "107",
        "vfb stuttgart" to "134",
        "stuttgart" to "134",
        "eintracht frankfurt" to "125",
        "lille" to "166",
        "nice" to "2502",
        "inter miami" to "20232",
        "al hilal" to "929",
        "al hilal sfc" to "929",
        "al nassr" to "817",
        "al nassr fc" to "817",
        "al ittihad" to "2276",
        "al ahli" to "8346",
        "al ahli saudi" to "8346",
        "al shabab" to "793",
        "al ettifaq" to "8363",
        "al fateh" to "13033",
        "al fayha" to "21827",
        "al feiha" to "21827",
        "al hazem" to "21964",
        "al khaleej" to "21829",
        "al kholood" to "22028",
        "al qadsiah" to "22022",
        "al qadisiyah" to "22022",
        "al riyadh" to "21965",
        "al taawoun" to "18459",
        "al taawon" to "18459",
        "neom" to "130899",
        "neom sc" to "130899",
        "abha" to "21833",
        "al diriyah" to "131746",
        "esperance" to "8377",
        "esperance sportive de tunis" to "8377",
        "al hilal omdurman" to "18832",
        "al merrikh" to "18831",
        "club africain" to "18816",
    )

    private val stripClubTokensRegex = Regex("\\b(?:fc|sc|cf|sfc|afc|ac|as|ss|us|rc|cd|ud|fk|sk|nk|sv|tsg|vfl|vfb|ogc|losc|sl|rcd|fsv|club|deportivo|balompie)\\b")
    private val stripArabicNoisePrefixRegex = Regex("^(?:نادي|فريق|مباراة|موعد\\s+مباراة|بث\\s+مباشر\\s+مباراة|تشكيل|ملخص|أهداف|مباشر)\\s+")
    private val stripArabicNoiseSuffixRegex = Regex("\\s+(?:اليوم|غدا|غداً|الان|الآن|مباشر|بث\\s+مباشر|تغطية\\s+حية|نتيجة|ملخص|أهداف)$")
    private val stripEnglishNoiseRegex = Regex("\\b(?:match|live|stream|highlights|preview|prediction|lineups|result|score|today|fixture|fixtures|vs)\\b")

    private val normalizedTeamKeyToArabic: Map<String, String> by lazy {
        val out = LinkedHashMap<String, String>(teamArabicMap.size * 2)
        for ((k, v) in teamArabicMap) {
            out[normalizeAsciiKey(k, stripAffixes = false)] = v
            val stripped = normalizeAsciiKey(k, stripAffixes = true)
            if (stripped.length >= 3) {
                out.putIfAbsent(stripped, v)
            }
        }
        out
    }

    private val arabicDisplayToCanonicalEnglish: Map<String, String> by lazy {
        val out = LinkedHashMap<String, String>()
        // Prioritize clean canonical English keys (prefer keys that match verified ESPN/TheSportsDB names)
        for ((enKey, arVal) in teamArabicMap) {
            val normAr = normalizeArabicKey(arVal)
            val normEn = normalizeAsciiKey(enKey, stripAffixes = true).ifBlank { enKey }
            if (normAr.isNotEmpty() && !out.containsKey(normAr)) {
                out[normAr] = normEn
            }
        }
        // Authoritative canonical English mappings for Arab & global clubs
        out["الهلال"] = "al hilal"
        out["الهلال السعودي"] = "al hilal"
        out["النصر"] = "al nassr"
        out["النصر السعودي"] = "al nassr"
        out["الاتحاد"] = "al ittihad"
        out["الاتحاد السعودي"] = "al ittihad"
        out["الاهلي السعودي"] = "al ahli"
        out["الاهلي المصري"] = "al ahly"
        out["الاهلي"] = "al ahly"
        out["الزمالك"] = "zamalek"
        out["بيراميدز"] = "pyramids"
        out["الشباب"] = "al shabab"
        out["الشباب السعودي"] = "al shabab"
        out["الاتفاق"] = "al ettifaq"
        out["الاتفاق السعودي"] = "al ettifaq"
        out["التعاون"] = "al taawoun"
        out["التعاون السعودي"] = "al taawoun"
        out["الفتح"] = "al fateh"
        out["الفتح السعودي"] = "al fateh"
        out["القادسية"] = "al qadsiah"
        out["القادسية السعودي"] = "al qadsiah"
        out["العين"] = "al ain"
        out["العين الاماراتي"] = "al ain"
        out["السد"] = "al sadd"
        out["السد القطري"] = "al sadd"
        out["الدحيل"] = "al duhail"
        out["الدحيل القطري"] = "al duhail"
        out["الوداد"] = "wydad casablanca"
        out["الوداد المغربي"] = "wydad casablanca"
        out["الرجاء"] = "raja casablanca"
        out["الرجاء المغربي"] = "raja casablanca"
        out["الترجي"] = "esperance"
        out["الترجي التونسي"] = "esperance"
        out["ريال مدريد"] = "real madrid"
        out["برشلونه"] = "barcelona"
        out["برشلونة"] = "barcelona"
        out["اتلتيكو مدريد"] = "atletico madrid"
        out["ليفربول"] = "liverpool"
        out["ارسنال"] = "arsenal"
        out["آرسنال"] = "arsenal"
        out["مانشستر سيتي"] = "manchester city"
        out["مانشستر يونايتد"] = "manchester united"
        out["تشيلسي"] = "chelsea"
        out["توتنهام"] = "tottenham"
        out["توتنهام هوتسبير"] = "tottenham hotspur"
        out["نيوكاسل"] = "newcastle united"
        out["نيوكاسل يونايتد"] = "newcastle united"
        out["بايرن ميونخ"] = "bayern munich"
        out["باير ليفركوزن"] = "bayer leverkusen"
        out["بوروسيا دورتموند"] = "borussia dortmund"
        out["دورتموند"] = "borussia dortmund"
        out["باريس سان جيرمان"] = "paris saint germain"
        out["يوفنتوس"] = "juventus"
        out["انتر ميلان"] = "inter milan"
        out["انتر"] = "inter milan"
        out["ميلان"] = "ac milan"
        out["روما"] = "as roma"
        out["نابولي"] = "napoli"
        out
    }

    private val sortedLongestKeys: List<Map.Entry<String, String>> by lazy {
        normalizedTeamKeyToArabic.entries
            .filter { it.key.length >= 4 }
            .sortedByDescending { it.key.length }
    }

    fun normalizeAsciiKey(raw: String, stripAffixes: Boolean = true): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace('&', ' ')
            .replace('-', ' ')
            .replace('.', ' ')
            .replace('/', ' ')
            .replace(Regex("[^a-z0-9\\s']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (!stripAffixes) return decomposed
        return decomposed
            .replace(stripClubTokensRegex, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun normalizeArabicKey(raw: String): String {
        return raw.trim()
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("^نادي\\s+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun sanitizeParsedTeamName(raw: String): String {
        var clean = raw.trim()
            .replace(Regex("[\\[\\](){}|•:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        // Repeatedly peel headline prefixes/suffixes like "موعد مباراة الهلال اليوم" -> "الهلال"
        repeat(3) {
            clean = clean
                .replace(stripArabicNoisePrefixRegex, "")
                .replace(stripArabicNoiseSuffixRegex, "")
                .trim()
        }
        if (containsLatinLetters(clean)) {
            clean = clean.replace(stripEnglishNoiseRegex, " ").replace(Regex("\\s+"), " ").trim()
        }
        return clean.trim(',', '.', '-', '_', ' ')
    }

    fun isPlausibleTeamName(raw: String): Boolean {
        val clean = sanitizeParsedTeamName(raw)
        if (clean.length !in 2..34) return false
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 4) return false
        val lower = clean.lowercase(Locale.ROOT)
        val bannedFragments = listOf(
            "google", "fixtures", "scores", "standings", "table", "news", "youtube", "today",
            "بث مباشر", "موعد", "القنوات الناقلة", "معلق", "نتيجة", "ترتيب", "تشكيلة", "جدول", "مباريات اليوم",
        )
        if (bannedFragments.any { lower.contains(it) }) return false
        // Must contain at least two letters
        return clean.count { it.isLetter() } >= 2
    }

    fun findArabicTeamName(raw: String): String? {
        val clean = sanitizeParsedTeamName(raw)
        if (clean.isEmpty()) return null

        if (!containsLatinLetters(clean)) {
            val normAr = normalizeArabicKey(clean)
            val canonicalEn = arabicDisplayToCanonicalEnglish[normAr]
            if (canonicalEn != null) {
                return teamArabicMap[canonicalEn] ?: clean
            }
            return clean
        }

        val exactRaw = normalizeAsciiKey(clean, stripAffixes = false)
        normalizedTeamKeyToArabic[exactRaw]?.let { return it }

        val stripped = normalizeAsciiKey(clean, stripAffixes = true)
        if (stripped.isNotBlank()) {
            normalizedTeamKeyToArabic[stripped]?.let { return it }
        }

        // Strict whole-word/token boundary matching (longest key first so e.g. "inter milan" beats "inter")
        val target = stripped.ifBlank { exactRaw }
        if (target.length >= 4) {
            for ((key, arabic) in sortedLongestKeys) {
                val pattern = Regex("(^|\\s)${Regex.escape(key)}($|\\s)")
                if (pattern.containsMatchIn(target)) {
                    return arabic
                }
            }
        }
        return null
    }

    fun canonicalizeEnglishLookup(teamName: String): String {
        val clean = sanitizeParsedTeamName(teamName)
        if (clean.isBlank()) return ""
        if (!containsLatinLetters(clean)) {
            val normAr = normalizeArabicKey(clean)
            return arabicDisplayToCanonicalEnglish[normAr] ?: ""
        }
        return normalizeAsciiKey(clean, stripAffixes = true)
            .ifBlank { normalizeAsciiKey(clean, stripAffixes = false) }
    }

    fun resolveStaticFallbackLogoUrl(teamName: String, sportSlug: String = "soccer"): String {
        val canonical = canonicalizeEnglishLookup(teamName)
        if (canonical.isBlank()) return ""
        if (sportSlug.equals("basketball", ignoreCase = true) || verifiedNbaAbbrMap.containsKey(canonical)) {
            val nbaAbbr = verifiedNbaAbbrMap[canonical]
                ?: verifiedNbaAbbrMap.entries.firstOrNull { canonical.contains(it.key) }?.value
            if (!nbaAbbr.isNullOrBlank()) {
                return "https://a.espncdn.com/i/teamlogos/nba/500/$nbaAbbr.png"
            }
        }
        val soccerId = verifiedSoccerEspnIds[canonical]
            ?: verifiedSoccerEspnIds.entries.firstOrNull { (k, _) ->
                Regex("(^|\\s)${Regex.escape(k)}($|\\s)").containsMatchIn(canonical)
            }?.value
        if (!soccerId.isNullOrBlank()) {
            return "https://a.espncdn.com/i/teamlogos/soccer/500/$soccerId.png"
        }
        return ""
    }

    fun containsLatinLetters(text: String): Boolean =
        text.any { ch -> (ch in 'A'..'Z') || (ch in 'a'..'z') }

    fun phoneticTransliterateToArabic(raw: String): String {
        val clean = sanitizeParsedTeamName(raw)
        if (clean.isEmpty() || !containsLatinLetters(clean)) return clean

        val words = clean
            .replace(stripClubTokensRegex, " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val mapped = words.map { word ->
            val low = word.lowercase(Locale.ROOT)
            when (low) {
                "al" -> "آل"
                "real" -> "ريال"
                "united" -> "يونايتد"
                "city" -> "سيتي"
                "athletic", "atletico" -> "أتلتيك"
                "sporting" -> "سبورتينغ"
                "club" -> "نادي"
                "olympique" -> "أولمبيك"
                "royal" -> "رويال"
                "saint", "st." -> "سانت"
                "new" -> "نيو"
                "grand", "gp" -> "جائزة"
                "prix" -> "كبرى"
                "open" -> "المفتوحة"
                else -> transliterateWordToArabic(word)
            }
        }
        return mapped.joinToString(" ").trim().ifBlank { clean }
    }

    private fun transliterateWordToArabic(word: String): String {
        val low = word.lowercase(Locale.ROOT)
        val out = StringBuilder()
        var i = 0
        while (i < low.length) {
            val rest = low.substring(i)
            val matchedDigraph = when {
                rest.startsWith("sh") -> "ش" to 2
                rest.startsWith("ch") -> "تش" to 2
                rest.startsWith("th") -> "ث" to 2
                rest.startsWith("ph") -> "ف" to 2
                rest.startsWith("kh") -> "خ" to 2
                rest.startsWith("gh") -> "غ" to 2
                rest.startsWith("oo") -> "و" to 2
                rest.startsWith("ee") || rest.startsWith("ea") -> "ي" to 2
                rest.startsWith("ou") || rest.startsWith("ow") -> "او" to 2
                rest.startsWith("ai") || rest.startsWith("ay") -> "اي" to 2
                rest.startsWith("tion") -> "شن" to 4
                rest.startsWith("qu") -> "كو" to 2
                else -> null
            }
            if (matchedDigraph != null) {
                out.append(matchedDigraph.first)
                i += matchedDigraph.second
                continue
            }
            val ch = low[i]
            val arabicChar = when (ch) {
                'a' -> if (i == 0) "أ" else "ا"
                'b' -> "ب"
                'c' -> {
                    val next = low.getOrNull(i + 1)
                    if (next == 'e' || next == 'i' || next == 'y') "س" else "ك"
                }
                'd' -> "د"
                'e' -> if (i == 0) "إي" else if (i == low.lastIndex) "" else "ي"
                'f' -> "ف"
                'g' -> {
                    val next = low.getOrNull(i + 1)
                    if (next == 'e' || next == 'i' || next == 'y') "ج" else "غ"
                }
                'h' -> "ه"
                'i' -> if (i == 0) "إي" else "ي"
                'j' -> "ج"
                'k' -> "ك"
                'l' -> "ل"
                'm' -> "م"
                'n' -> "ن"
                'o' -> if (i == 0) "أو" else "و"
                'p' -> "ب"
                'q' -> "ك"
                'r' -> "ر"
                's' -> "س"
                't' -> "ت"
                'u' -> if (i == 0) "أو" else "و"
                'v' -> "ف"
                'w' -> "و"
                'x' -> "كس"
                'y' -> "ي"
                'z' -> "ز"
                in '0'..'9' -> ch.toString()
                '-' -> " "
                else -> ""
            }
            out.append(arabicChar)
            i++
        }
        return out.toString()
    }
}
