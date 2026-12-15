package com.example.data.network

import java.util.Locale

internal object WorldSportsDictionary {

    val leagueArabicMap: Map<String, String> = mapOf(
        // Arab & Regional Tournaments
        "saudi pro league" to "دوري روشن السعودي",
        "saudi arabian pro league" to "دوري روشن السعودي",
        "roshn saudi league" to "دوري روشن السعودي",
        "saudi king's cup" to "كأس خادم الحرمين الشريفين",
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
        "caf champions league" to "دوري أبطال أفريقيا",
        "caf confederation cup" to "كأس الكونفدرالية الأفريقية",
        "africa cup of nations" to "كأس أمم أفريقيا",
        "caf.cl" to "دوري أبطال أفريقيا",
        "arab club champions cup" to "كأس العرب للأندية",
        "gulf cup" to "كأس الخليج العربي",
        // European & Global Football Tournaments
        "uefa champions league" to "دوري أبطال أوروبا",
        "uefa.champions" to "دوري أبطال أوروبا",
        "uefa europa league" to "الدوري الأوروبي",
        "uefa.europa" to "الدوري الأوروبي",
        "uefa conference league" to "دوري المؤتمر الأوروبي",
        "uefa.europa.conf" to "دوري المؤتمر الأوروبي",
        "uefa nations league" to "دوري الأمم الأوروبية",
        "uefa super cup" to "كأس السوبر الأوروبي",
        "uefa european championship" to "بطولة أمم أوروبا (يورو)",
        "english premier league" to "الدوري الإنجليزي الممتاز",
        "premier league" to "الدوري الإنجليزي الممتاز",
        "eng.1" to "الدوري الإنجليزي الممتاز",
        "fa cup" to "كأس الاتحاد الإنجليزي",
        "efl cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "carabao cup" to "كأس الرابطة الإنجليزية (كاراباو)",
        "spanish laliga" to "الدوري الإسباني",
        "laliga" to "الدوري الإسباني",
        "esp.1" to "الدوري الإسباني",
        "copa del rey" to "كأس ملك إسبانيا",
        "italian serie a" to "الدوري الإيطالي",
        "serie a" to "الدوري الإيطالي",
        "ita.1" to "الدوري الإيطالي",
        "coppa italia" to "كأس إيطاليا",
        "german bundesliga" to "الدوري الألماني",
        "bundesliga" to "الدوري الألماني",
        "ger.1" to "الدوري الألماني",
        "dfb-pokal" to "كأس ألمانيا",
        "french ligue 1" to "الدوري الفرنسي",
        "ligue 1" to "الدوري الفرنسي",
        "fra.1" to "الدوري الفرنسي",
        "coupe de france" to "كأس فرنسا",
        "mls" to "الدوري الأمريكي MLS",
        "usa.1" to "الدوري الأمريكي MLS",
        "fifa world cup" to "كأس العالم FIFA",
        "fifa club world cup" to "كأس العالم للأندية",
        "fifa.world" to "كأس العالم FIFA",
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
        "al nassr" to "النصر السعودي",
        "al-nassr" to "النصر السعودي",
        "al ittihad" to "الاتحاد السعودي",
        "al-ittihad" to "الاتحاد السعودي",
        "al ahli" to "الأهلي السعودي",
        "al-ahli" to "الأهلي السعودي",
        "al shabab" to "الشباب السعودي",
        "al ettifaq" to "الاتفاق السعودي",
        "al taawoun" to "التعاون السعودي",
        "al fateh" to "الفتح السعودي",
        "al qadsiah" to "القادسية السعودي",
        "al qadisiyah" to "القادسية السعودي",
        "al fayha" to "الفيحاء السعودي",
        "al feiha" to "الفيحاء السعودي",
        "al raed" to "الرائد السعودي",
        "al khaleej" to "الخليج السعودي",
        "damac" to "ضمك السعودي",
        "al riyadh" to "الرياض السعودي",
        "al okhdood" to "الأخدود السعودي",
        "al orobah" to "العروبة السعودي",
        "al kholood" to "الخلود السعودي",
        "al wehda" to "الوحدة السعودي",
        "al hazem" to "الحزم السعودي",
        "abha" to "أبها السعودي",
        "al tai" to "الطائي السعودي",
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
        "sepahan" to "سباهان",
        "al shorta" to "الشرطة العراقي",
        "al quwa al jawiya" to "القوة الجوية العراقي",
        "al zawraa" to "الزوراء العراقي",
        "al faisaly" to "الفيصلي الأردني",
        "al wehdat" to "الوحدات الأردني",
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
        "zamalek" to "الزمالك",
        "el zamalek" to "الزمالك",
        "pyramids" to "بيراميدز",
        "pyramids fc" to "بيراميدز",
        "ismaily" to "الإسماعيلي",
        "al masry" to "المصري البورسعيدي",
        "al ittihad alexandria" to "الاتحاد السكندري",
        "ceramica cleopatra" to "سيراميكا كليوباترا",
        "modern sport" to "مودرن سبورت",
        "future fc" to "مودرن سبورت",
        "smouha" to "سموحة",
        "enppi" to "إنبي",
        "zed fc" to "زد إف سي",
        "national bank" to "البنك الأهلي",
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
        "chelsea" to "تشيلسي",
        "newcastle" to "نيوكاسل يونايتد",
        "newcastle united" to "نيوكاسل يونايتد",
        "manchester united" to "مانشستر يونايتد",
        "man united" to "مانشستر يونايتد",
        "west ham" to "وست هام يونايتد",
        "west ham united" to "وست هام يونايتد",
        "crystal palace" to "كريستال بالاس",
        "brighton" to "برايتون",
        "brighton & hove albion" to "برايتون",
        "bournemouth" to "بورنموث",
        "afc bournemouth" to "بورنموث",
        "fulham" to "فولهام",
        "wolves" to "وولفرهامبتون",
        "wolverhampton" to "وولفرهامبتون",
        "wolverhampton wanderers" to "وولفرهامبتون",
        "everton" to "إيفرتون",
        "brentford" to "برينتفورد",
        "nottingham forest" to "نوتنغهام فورست",
        "nottm forest" to "نوتنغهام فورست",
        "leicester" to "ليستر سيتي",
        "leicester city" to "ليستر سيتي",
        "ipswich" to "إيبسويتش تاون",
        "ipswich town" to "إيبسويتش تاون",
        "southampton" to "ساوثهامبتون",
        "leeds united" to "ليدز يونايتد",
        "burnley" to "بيرنلي",
        "sunderland" to "سندرلاند",
        // Spanish La Liga
        "real madrid" to "ريال مدريد",
        "barcelona" to "برشلونة",
        "fc barcelona" to "برشلونة",
        "atletico madrid" to "أتلتيكو مدريد",
        "atlético madrid" to "أتلتيكو مدريد",
        "girona" to "جيرونا",
        "athletic club" to "أتلتيك بلباو",
        "athletic bilbao" to "أتلتيك بلباو",
        "real sociedad" to "ريال سوسيداد",
        "real betis" to "ريال بيتيس",
        "villarreal" to "فياريال",
        "valencia" to "فالنسيا",
        "sevilla" to "إشبيلية",
        "osasuna" to "أوساسونا",
        "celta vigo" to "سيلتا فيغو",
        "mallorca" to "ريال مايوركا",
        "getafe" to "خيتافي",
        "rayo vallecano" to "رايو فاليكانو",
        "alaves" to "ديبورتيفو ألافيس",
        "deportivo alaves" to "ديبورتيفو ألافيس",
        "las palmas" to "لاس بالماس",
        "espanyol" to "إسبانيول",
        "leganes" to "ليغانيس",
        "real valladolid" to "بلد الوليد",
        // Italian Serie A
        "inter milan" to "إنتر ميلان",
        "inter" to "إنتر ميلان",
        "internazionale" to "إنتر ميلان",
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
        // German Bundesliga
        "bayern munich" to "بايرن ميونخ",
        "bayern münchen" to "بايرن ميونخ",
        "bayern" to "بايرن ميونخ",
        "bayer leverkusen" to "باير ليفركوزن",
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
        "borussia mönchengladbach" to "بوروسيا مونشنغلادباخ",
        "monchengladbach" to "بوروسيا مونشنغلادباخ",
        "union berlin" to "يونيون برلين",
        "bochum" to "بوخوم",
        "st. pauli" to "سانت باولي",
        "holstein kiel" to "هولشتاين كيل",
        // French Ligue 1
        "paris saint-germain" to "باريس سان جيرمان",
        "psg" to "باريس سان جيرمان",
        "monaco" to "موناكو",
        "as monaco" to "موناكو",
        "stade brestois" to "بريست",
        "brest" to "بريست",
        "lille" to "ليل",
        "nice" to "نيس",
        "lyon" to "أولمبيك ليون",
        "olympique lyonnais" to "أولمبيك ليون",
        "lens" to "لانس",
        "marseille" to "أولمبيك مارسيليا",
        "olympique marseille" to "أولمبيك مارسيليا",
        "reims" to "ريمس",
        "rennes" to "رين",
        "toulouse" to "تولوز",
        "strasbourg" to "ستراسبورغ",
        "montpellier" to "مونبلييه",
        "nantes" to "نانت",
        "le havre" to "لوهافر",
        "auxerre" to "أوكسير",
        "angers" to "أنغيه",
        "saint-etienne" to "سانت إتيان",
        // Other UCL / Americas / Notable Clubs
        "benfica" to "بنفيكا",
        "porto" to "بورتو",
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
        "besiktas" to "بشكتاش",
        "shakhtar donetsk" to "شاختار دونيتسك",
        "red bull salzburg" to "ريد بول سالزبورغ",
        "sturm graz" to "شتورم غراتس",
        "sparta prague" to "سبارتا براغ",
        "dinamo zagreb" to "دينامو زغرب",
        "red star belgrade" to "النجم الأحمر",
        "young boys" to "يانغ بويز",
        "slovan bratislava" to "سلوفان براتيسلافا",
        "inter miami" to "إنتر ميامي",
        "inter miami cf" to "إنتر ميامي",
        "la galaxy" to "لوس أنجلوس غالاكسي",
        "lafc" to "لوس أنجلوس إف سي",
        "boca juniors" to "بوكا جونيورز",
        "river plate" to "ريفر بليت",
        "flamengo" to "فلامنغو",
        "palmeiras" to "بالميراس",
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
        "sixers" to "فيلادلفيا سيفنتي سيكسرز",
        "thunder" to "أوكلاهوما سيتي ثاندر",
        "timberwolves" to "مينيسوتا تمبروولفز",
        "cavaliers" to "كليفلاند كافالييرز",
        "cavs" to "كليفلاند كافالييرز",
        "pacers" to "إنديانا بيسرز",
        "magic" to "أورلاندو ماجيك",
        "rockets" to "هيوستن روكتس",
        "grizzlies" to "ميمفيس غريزليز",
        "spurs" to "سان أنطونيو سبيرز",
        "kings" to "سكرامنتو كينغز",
        "pelicans" to "نيو أورليانز بيليكانز",
        "bulls" to "شيكاغو بولز",
        "hawks" to "أتلانتا هوكس",
        "nets" to "بروكلين نتس",
        "raptors" to "تورونتو رابتورز",
        "pistons" to "ديترويت بيستونز",
        "hornets" to "شارلوت هورنتس",
        "wizards" to "واشنطن ويزاردز",
        "jazz" to "يوتا جاز",
        "trail blazers" to "بورتلاند تريل بليزرز",
        "blazers" to "بورتلاند تريل بليزرز",
    )

    fun containsLatinLetters(text: String): Boolean =
        text.any { ch -> (ch in 'A'..'Z') || (ch in 'a'..'z') }

    fun phoneticTransliterateToArabic(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty() || !containsLatinLetters(clean)) return clean

        val words = clean
            .replace("FC", "", ignoreCase = true)
            .replace("SC", "", ignoreCase = true)
            .replace("CF", "", ignoreCase = true)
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
