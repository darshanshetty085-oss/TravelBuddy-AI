package com.travelbuddy.service;

import java.util.List;

/**
 * Rich, structured Indian tourism knowledge catalog used by {@link ChatbotService}
 * to answer broad destination queries, specific sub-questions (best time, budget, transport, food, itinerary),
 * and practical tourist logistics across India.
 */
public final class TravelKnowledgeCatalog {

    private TravelKnowledgeCatalog() {}

    public record DestinationGuide(
        String topic,
        List<String> aliases,
        String tagline,
        String overview,
        String bestTime,
        String budgetRange,
        String howToReach,
        String topPlaces,
        String localFood,
        String itinerary,
        List<String> followUps
    ) {}

    public record PracticalTopic(
        String id,
        List<String> keywords,
        String title,
        String answer,
        List<String> followUps
    ) {}

    public static final List<DestinationGuide> DESTINATIONS = List.of(
        new DestinationGuide(
            "Goa",
            List.of("goa", "north goa", "south goa", "panaji", "panjim", "baga", "calangute", "anjuna", "palolem", "old goa"),
            "Sun-kissed beaches, Portuguese heritage, vibrant nightlife & laid-back coastal vibes",
            "Goa blends golden Arabian Sea beaches with 450 years of Indo-Portuguese culture. **North Goa** (Baga, Anjuna, Vagator) is famous for beach shacks, flea markets, and nightlife, while **South Goa** (Palolem, Agonda, Colva) offers peaceful coves, luxury resorts, and dolphin-spotting.",
            "**November to February** is ideal (20°C–30°C, sunny skies, peak beach season). **June to September** brings lush green monsoon waterfalls like Dudhsagar.",
            "**Backpacker:** ₹1,500–₹2,800/day | **Mid-range:** ₹4,000–₹8,000/day | **Luxury:** ₹12,000+/day. Scooter rentals cost ₹350–₹500/day.",
            "**By Air:** Mopa (GOX) for North Goa & Dabolim (GOI) for South Goa. **By Rail:** Madgaon (MAO) & Thivim (THIV). **By Road:** Overnight buses from Mumbai/Pune/Bengaluru.",
            "• **North Goa:** Fort Aguada, Chapora Fort, Anjuna Flea Market, Baga & Vagator Beach\n• **Heritage:** Basilica of Bom Jesus & Se Cathedral (Old Goa), Fontainhas Latin Quarter\n• **South Goa:** Palolem Beach, Cabo de Rama Fort, Dudhsagar Waterfalls",
            "Goan Fish Curry & Rice, Pork Vindaloo, Chicken Xacuti, Bebinca (layered dessert), Poi bread, and Feni.",
            "**3-Day Goa Plan:**\n• **Day 1:** Fort Aguada, Candolim/Baga Beach, sunset at Chapora Fort & Vagator shacks.\n• **Day 2:** Old Goa churches, Fontainhas heritage walk in Panaji, Mandovi river cruise.\n• **Day 3:** South Goa relaxation at Palolem/Agonda Beach or Dudhsagar Falls jeep safari.",
            List.of("Best time to visit Goa", "Goa budget breakdown", "Goa food to try", "How to reach Goa")
        ),
        new DestinationGuide(
            "Mumbai",
            List.of("mumbai", "bombay", "colaba", "marine drive", "gateway of india", "elephanta", "juhu", "bandra"),
            "India's vibrant financial & Bollywood capital along the Arabian Sea",
            "Mumbai is an energetic coastal metropolis famous for Victorian Gothic architecture, colonial landmarks, bustling street food, Bollywood studios, and sweeping seafronts.",
            "**November to February** offers pleasant, breezy weather (18°C–30°C). Avoid heavy monsoon downpours in July unless you love dramatic coastal rains.",
            "**Budget:** ₹2,000–₹3,500/day | **Mid-range:** ₹5,500–₹10,000/day | **Luxury:** ₹15,000+/day.",
            "**By Air:** Chhatrapati Shivaji Maharaj International Airport (BOM). **By Rail:** CSMT, Mumbai Central, Bandra Terminus. Local trains & Metro Line 1/2A/7 connect the city.",
            "• **South Mumbai:** Gateway of India, Taj Mahal Palace, Marine Drive, Chhatrapati Shivaji Maharaj Museum, Kala Ghoda\n• **Island & Sea:** Elephanta Caves (ferry from Gateway), Haji Ali Dargah\n• **Suburbs:** Bandra Bandstand, Juhu Beach, Sanjay Gandhi National Park & Kanheri Caves",
            "Vada Pav, Pav Bhaji, Bombay Sandwich, Bhel Puri at Chowpatty, Berry Pulao at Britannia & Co., and late-night kebabs at Bademiya.",
            "**2-Day Mumbai Plan:**\n• **Day 1:** Morning ferry to Elephanta Caves, Gateway of India, Kala Ghoda art district, sunset walk on Marine Drive.\n• **Day 2:** Siddhivinayak Temple, Bandra-Worli Sea Link, street food at Juhu Beach & Colaba Causeway shopping.",
            List.of("Find hotels in Mumbai", "Mumbai street food", "Ticket prices in Mumbai", "Best time for Mumbai")
        ),
        new DestinationGuide(
            "Jaipur",
            List.of("jaipur", "pink city", "hawa mahal", "amber fort", "amer fort", "city palace", "nahargarh", "rajasthan"),
            "The Royal Pink City of palaces, hilltop forts & vibrant bazaars",
            "Jaipur, the capital of Rajasthan and a pillar of the Golden Triangle, dazzles with terracotta-pink facades, UNESCO hill forts, royal observatories, and handcrafted textiles/jewelry.",
            "**October to March** is best (10°C–26°C). Summers (April–June) are very hot (40°C+).",
            "**Budget:** ₹1,500–₹2,800/day | **Mid-range:** ₹4,000–₹8,500/day | **Heritage Palaces:** ₹12,000+/day.",
            "**By Air:** Jaipur International Airport (JAI). **By Rail:** Jaipur Junction (well connected to Delhi via Vande Bharat/Shatabdi in ~4.5 hrs). **By Road:** 5 hrs from Delhi via NH48.",
            "• Amber (Amer) Fort & Sheesh Mahal\n• Hawa Mahal (Palace of Winds)\n• City Palace & Jantar Mantar (UNESCO)\n• Nahargarh Fort (sunset views) & Jal Mahal\n• Johari & Bapu Bazaar",
            "Dal Baati Churma, Pyaaz Kachori (Rawat Mishtan), Ghewar, Laal Maas, and Lassi in earthen kulhads.",
            "**2-Day Jaipur Plan:**\n• **Day 1:** Morning at Amber Fort & Panna Meena Ka Kund, Jal Mahal photo stop, afternoon at City Palace & Jantar Mantar, sunset at Nahargarh Fort.\n• **Day 2:** Sunrise at Hawa Mahal, Albert Hall Museum, shopping at Johari Bazaar, evening cultural dinner at Chokhi Dhani.",
            List.of("Golden Triangle Tour", "Jaipur local food", "Jaipur 2-day itinerary", "Best time for Jaipur")
        ),
        new DestinationGuide(
            "Udaipur",
            List.of("udaipur", "city of lakes", "lake pichola", "city palace udaipur", "fateh sagar", "monsoon palace"),
            "Romantic City of Lakes framed by the Aravalli Hills",
            "Udaipur is renowned for shimmering lakes, marble island palaces, narrow heritage lanes, and rooftop sunset dining overlooking Lake Pichola.",
            "**October to March** is ideal for boat rides and heritage walks; **July–September** turns the Aravallis lush green.",
            "**Budget:** ₹1,800–₹3,000/day | **Mid-range:** ₹4,500–₹9,000/day | **Lakefront Luxury:** ₹15,000+/day.",
            "**By Air:** Maharana Pratap Airport (UDR, 22 km from city). **By Rail:** Udaipur City (UDZ). **By Road:** ~6 hrs from Jaipur or Ahmedabad.",
            "• City Palace Museum & Crystal Gallery\n• Boat ride on Lake Pichola to Jag Mandir\n• Bagore Ki Haveli (evening Dharohar folk dance)\n• Monsoon Palace (Sajjangarh) & Fateh Sagar Lake\n• Saheliyon Ki Bari",
            "Dal Baati Churma, Mirchi Bada, Kadhi Kachori, and Mewari Thali by Lake Pichola.",
            "**2-Day Udaipur Plan:**\n• **Day 1:** City Palace, Jagdish Temple, sunset boat ride on Lake Pichola, Bagore Ki Haveli cultural show.\n• **Day 2:** Saheliyon Ki Bari, Fateh Sagar Lake, Karni Mata Ropeway, sunset at Monsoon Palace.",
            List.of("Best time for Udaipur", "Udaipur budget", "Jaipur vs Udaipur", "Udaipur food")
        ),
        new DestinationGuide(
            "Delhi",
            List.of("delhi", "new delhi", "old delhi", "qutub minar", "red fort", "india gate", "chandni chowk", "lotus temple", "humayun"),
            "A living tapestry of Mughal monuments, Lutyens boulevards & legendary street food",
            "India's capital blends ancient empires with modern vibrancy—spanning Old Delhi's 17th-century Mughal lanes to New Delhi's grand avenues, museums, and metro network.",
            "**October to March** is the most comfortable season (pleasant days, cool evenings). Avoid peak May–June heatwaves.",
            "**Budget:** ₹1,500–₹3,000/day | **Mid-range:** ₹4,500–₹9,000/day | **Luxury:** ₹14,000+/day.",
            "**By Air:** Indira Gandhi International Airport (DEL). **By Rail:** New Delhi (NDLS), Old Delhi, Hazrat Nizamuddin. Delhi Metro connects almost every monument.",
            "• **UNESCO Sites:** Red Fort, Qutub Minar, Humayun's Tomb\n• **Landmarks:** India Gate, Akshardham Temple, Lotus Temple, Jama Masjid\n• **Markets:** Chandni Chowk, Khan Market, Dilli Haat, Connaught Place",
            "Chole Bhature, Parathas at Paranthe Wali Gali, Butter Chicken, Chaat, Kebabs near Jama Masjid, and Momos.",
            "**2-Day Delhi Plan:**\n• **Day 1 (Old & Central):** Red Fort, Jama Masjid, Chandni Chowk rickshaw/food walk, India Gate at dusk.\n• **Day 2 (South & Modern):** Humayun's Tomb, Qutub Minar, Lotus Temple, evening shopping & crafts at Dilli Haat.",
            List.of("Golden Triangle Tour", "Delhi street food", "How to reach Delhi", "Best time for Delhi")
        ),
        new DestinationGuide(
            "Agra",
            List.of("agra", "taj mahal", "agra fort", "fatehpur sikri", "mehtab bagh"),
            "Home of the Taj Mahal and Mughal architectural masterpieces",
            "Agra sits along the Yamuna River and showcases the zenith of Mughal architecture—anchored by the ivory-white **Taj Mahal**, massive **Agra Fort**, and **Fatehpur Sikri**.",
            "**October to March** offers crisp mornings ideal for sunrise at the Taj Mahal. Note: **Taj Mahal is closed on Fridays**.",
            "**Budget:** ₹1,500–₹2,500/day | **Mid-range:** ₹4,000–₹7,500/day. Taj Mahal entry: ₹50 (Indian) + ₹200 mausoleum; ₹1,100 + ₹200 (Foreign).",
            "**By Rail:** Gatimaan Express / Vande Bharat from Delhi takes ~1 hr 40 min to Agra Cantt (AGC). **By Road:** ~3 hrs from Delhi via Yamuna Expressway.",
            "• Taj Mahal (enter at 6:00 AM sunrise for fewest crowds)\n• Agra Fort (UNESCO)\n• Mehtab Bagh (sunset view across the Yamuna)\n• Itimad-ud-Daulah ('Baby Taj') & Fatehpur Sikri",
            "Agra Petha (translucent sweet), Bedai & Jalebi for breakfast, Mughlai kebabs, and Dalmoth.",
            "**1-Day Agra Plan:**\n• **6:00 AM:** Sunrise at Taj Mahal.\n• **10:00 AM:** Agra Fort.\n• **2:00 PM:** Baby Taj & local marble inlay workshop.\n• **5:00 PM:** Sunset view of the Taj from Mehtab Bagh.",
            List.of("Golden Triangle Tour", "Taj Mahal timings & tickets", "How to reach Agra", "Best time for Agra")
        ),
        new DestinationGuide(
            "Varanasi",
            List.of("varanasi", "banaras", "kashi", "ganga aarti", "ghats", "sarnath", "dashashwamedh"),
            "The timeless spiritual capital on the sacred banks of the Ganges",
            "Varanasi (Kashi) is one of the world's oldest continuously inhabited cities, famed for mesmerizing sunrise boat rides, evening Ganga Aarti rituals, narrow alleyways, and nearby Buddhist heritage at Sarnath.",
            "**October to March** has cool mornings and clear skies for dawn boat rides on the Ganga.",
            "**Budget:** ₹1,200–₹2,500/day | **Mid-range:** ₹3,500–₹7,000/day | **Boutique Riverside:** ₹10,000+/day.",
            "**By Air:** Lal Bahadur Shastri Airport (VNS). **By Rail:** Varanasi Junction (BSB) & Banaras (BSBS); Vande Bharat connects Delhi in ~8 hrs.",
            "• Dashashwamedh Ghat (7:00 PM Ganga Aarti)\n• Sunrise rowboat ride from Assi Ghat to Manikarnika Ghat\n• Kashi Vishwanath Temple Corridor\n• Sarnath (where Buddha gave his first sermon)",
            "Kachori Sabzi, Banarasi Tamatar Chaat, Malaiyyo (winter milk foam sweet), Thandai, and Banarasi Paan.",
            "**2-Day Varanasi Plan:**\n• **Day 1:** Dawn boat ride along the ghats, Kashi Vishwanath Temple, heritage walk through Vishwanath Gali, evening Ganga Aarti at Dashashwamedh Ghat.\n• **Day 2:** Morning excursion to Sarnath (Dhamek Stupa & museum), evening Assi Ghat Subah-e-Banaras.",
            List.of("Varanasi Ganga Aarti timings", "Best time for Varanasi", "Varanasi food", "How to reach Varanasi")
        ),
        new DestinationGuide(
            "Rishikesh",
            List.of("rishikesh", "laxman jhula", "ram jhula", "rafting", "yoga capital", "haridwar", "triveni ghat"),
            "Yoga Capital of the World & India's premier white-water rafting hub",
            "Nestled where the emerald Ganges emerges from the Himalayan foothills, Rishikesh pairs peaceful ashrams and evening Ganga Aarti with thrilling river rafting, bungee jumping, and riverside cafes.",
            "**September to June** (best weather: **Oct–Nov & Feb–April**). Rafting closes during peak monsoon (July–August).",
            "**Budget:** ₹1,200–₹2,500/day | **Mid-range:** ₹3,500–₹6,500/day. 16 km Rafting: ₹600–₹1,200/person.",
            "**By Air:** Jolly Grant Airport, Dehradun (DED, 20 km). **By Rail:** Haridwar Junction (HW, 45 min away) or Yog Nagari Rishikesh (YNRK). **By Road:** ~5.5 hrs from Delhi.",
            "• White-water rafting (Shivpuri to Laxman Jhula)\n• Beatles Ashram (Chaurasi Kutia)\n• Triveni Ghat & Parmarth Niketan Ganga Aarti\n• Ram Jhula, Neer Garh Waterfall & Jumpin Heights Bungee",
            "Aloo Puri, Chole Bhature, fresh wood-fired cafe pizzas, Ayurvedic herbal teas, and satvik thalis.",
            "**2-Day Rishikesh Plan:**\n• **Day 1:** Morning yoga session, Beatles Ashram, cafe hopping near Ram Jhula, evening Ganga Aarti at Parmarth Niketan.\n• **Day 2:** 16 km Ganges river rafting adventure, Neer Garh Waterfall trek.",
            List.of("Rishikesh rafting season", "Rishikesh budget", "How to reach Rishikesh", "Best time for Rishikesh")
        ),
        new DestinationGuide(
            "Hampi",
            List.of("hampi", "vijayanagara", "virupaksha", "vittala temple", "karnataka heritage", "tungabhadra"),
            "Surreal boulder-strewn UNESCO ruins of the Vijayanagara Empire",
            "Hampi is an open-air museum of 14th-century granite temples, royal enclosures, stone chariots, and giant golden boulders beside the Tungabhadra River.",
            "**October to February** is pleasant (18°C–30°C). Summers are very hot among the granite boulders.",
            "**Budget:** ₹1,200–₹2,200/day | **Mid-range:** ₹3,500–₹6,500/day. Bicycle/moped rental ~₹150–₹400/day.",
            "**By Rail:** Hosapete Junction (HPT, 13 km away). **By Air:** Jindal Vijaynagar (VDY, 40 km) or Hubballi (HBX). **By Road:** Overnight buses from Bengaluru (~6.5 hrs) or Goa.",
            "• Vittala Temple & iconic Stone Chariot\n• Virupaksha Temple & Hemakuta Hill sunset\n• Matanga Hill sunrise\n• Lotus Mahal, Elephant Stables & Hippie Island (Sanapur Lake coracle ride)",
            "South Indian Bisi Bele Bath, Jolada Rotti, Mango Tree riverside cafe thalis, and filter coffee.",
            "**2-Day Hampi Plan:**\n• **Day 1:** Sunrise at Matanga Hill, Virupaksha Temple, Royal Enclosure, Lotus Mahal, sunset at Hemakuta Hill.\n• **Day 2:** Morning Vittala Temple (Stone Chariot & musical pillars), afternoon coracle ride & boulder views at Sanapur/Anjanadri Hill.",
            List.of("How to reach Hampi", "Best time for Hampi", "Hampi 2-day itinerary", "Hampi budget")
        ),
        new DestinationGuide(
            "Bengaluru",
            List.of("bengaluru", "bangalore", "lalbagh", "cubbon park", "nandi hills", "koramangala", "indiranagar"),
            "India's Garden City, craft-beer & startup hub with pleasant year-round weather",
            "Bengaluru combines leafy botanical parks, Victorian-era palaces, thriving microbreweries, specialty coffee culture, and easy weekend escapes to Mysore, Coorg, and Nandi Hills.",
            "**Year-round destination!** Best from **October to February** (15°C–27°C); pleasant evenings even in summer.",
            "**Budget:** ₹1,800–₹3,200/day | **Mid-range:** ₹4,500–₹8,500/day | **Luxury:** ₹12,000+/day.",
            "**By Air:** Kempegowda International Airport (BLR). **By Rail:** KSR Bengaluru (SBC) & Yesvantpur. Namma Metro connects major hubs.",
            "• Lalbagh Botanical Garden & Cubbon Park\n• Bangalore Palace & Vidhana Soudha\n• VV Puram Food Street & Church Street\n• Sunrise at Nandi Hills (60 km)",
            "Masala Dosa at MTR / Vidyarthi Bhavan, Bisi Bele Bath, Filter Coffee, Idli Vada, and craft brews in Indiranagar.",
            "**2-Day Bengaluru Plan:**\n• **Day 1:** Morning walk in Cubbon Park, Bangalore Palace, lunch at MTR, evening on Church Street & Indiranagar.\n• **Day 2:** Sunrise drive to Nandi Hills or Lalbagh Glass House, evening at VV Puram Food Street.",
            List.of("Weekend trips from Bangalore", "Bangalore food", "Best time for Bangalore", "How to reach Bangalore")
        ),
        new DestinationGuide(
            "Coorg",
            List.of("coorg", "kodagu", "madikeri", "abbey falls", "raja seat", "coffee plantation"),
            "Misty Scotland of India with emerald coffee estates & waterfalls",
            "Coorg (Kodagu) in Karnataka's Western Ghats is famous for aromatic coffee and spice plantations, misty hills, Kodava hospitality, and refreshing waterfalls.",
            "**October to March** for crisp weather; **June to September** for dramatic monsoon mist and roaring waterfalls.",
            "**Budget:** ₹2,000–₹3,500/day | **Estate Homestays:** ₹4,000–₹8,000/day.",
            "**By Road:** ~5.5 hrs from Bengaluru (265 km) or 3 hrs from Mysuru. **Nearest Rail/Air:** Mysuru (MYQ) or Mangalore (IXE).",
            "• Abbey Falls & Iruppu Falls\n• Raja's Seat sunset point (Madikeri)\n• Dubare Elephant Camp & Namdroling Monastery (Golden Temple, Bylakuppe)\n• Coffee plantation tour & Mandalpatti Jeep Safari",
            "Pandi Curry (Kodava pork), Bamboo Shoot Curry, Akki Roti, and freshly brewed Coorg filter coffee.",
            "**2-Day Coorg Plan:**\n• **Day 1:** Namdroling Golden Temple en route, Dubare Elephant Camp, sunset at Raja's Seat.\n• **Day 2:** Morning Mandalpatti sunrise, Abbey Falls, guided coffee & spice plantation walk.",
            List.of("Weekend trips from Bangalore", "Coorg budget", "Best time for Coorg", "How to reach Coorg")
        ),
        new DestinationGuide(
            "Mysore",
            List.of("mysore", "mysuru", "mysore palace", "chamundi", "brindavan gardens", "oorg"),
            "City of Palaces, silk, sandalwood & royal Dussehra heritage",
            "Mysuru showcases the grandeur of the Wodeyar dynasty—anchored by the illuminated Mysore Palace, hilltop Chamundi Temple, bustling Devaraja Market, and Mysore Pak sweets.",
            "**October to March** (especially spectacular during **Dasara/Dussehra** in October!).",
            "**Budget:** ₹1,400–₹2,500/day | **Mid-range:** ₹3,500–₹7,000/day.",
            "**By Rail:** ~2 hrs from Bengaluru via Shatabdi/Vande Bharat/Tippu Express. **By Road:** ~2.5 hrs via Bengaluru–Mysuru Expressway.",
            "• Mysore Palace (illuminated Sundays & holidays 7–8 PM)\n• Chamundi Hills & Nandi Statue\n• Devaraja Market & St. Philomena's Cathedral\n• Brindavan Gardens & Srirangapatna",
            "Mysore Masala Dosa, melt-in-the-mouth Mysore Pak (Guru Sweet Mart), and Maddur Vada.",
            "**1-Day Mysore Plan:**\n• **Morning:** Chamundi Hills & Devaraja Market.\n• **Afternoon:** Mysore Palace & Jaganmohan Art Gallery.\n• **Evening:** Brindavan Gardens musical fountain or Sunday Palace illumination.",
            List.of("Weekend trips from Bangalore", "Mysore Palace timings", "Mysore food", "How to reach Mysore")
        ),
        new DestinationGuide(
            "Ooty",
            List.of("ooty", "udhagamandalam", "coonoor", "nilgiri", "toy train", "doddabetta", "ooty lake"),
            "Queen of the Nilgiris with heritage toy train & rolling tea estates",
            "Ooty sits high in Tamil Nadu's Nilgiri Hills, beloved for its UNESCO Nilgiri Mountain Railway toy train, manicured botanical gardens, eucalyptus forests, and neighboring Coonoor tea gardens.",
            "**March to June** (cool summer escape) and **September to November** (post-monsoon clear views).",
            "**Budget:** ₹1,800–₹3,000/day | **Mid-range:** ₹4,000–₹7,500/day.",
            "**By Rail:** Take the scenic **Nilgiri Mountain Railway Toy Train** from Mettupalayam/Coonoor. **By Air:** Coimbatore (CJB, 88 km). **By Road:** 6 hrs from Bengaluru via Bandipur.",
            "• Nilgiri Toy Train ride (Ooty–Coonoor)\n• Botanical Gardens & Rose Garden\n• Doddabetta Peak & Pykara Falls\n• Sim's Park & Dolphin's Nose in Coonoor",
            "Homemade Ooty chocolates, Nilgiri spiced tea, Varkey (flaky biscuit), and hot masala corn.",
            "**2-Day Ooty Plan:**\n• **Day 1:** Botanical Garden, Doddabetta Peak, Ooty Lake boating.\n• **Day 2:** Toy train to Coonoor, Sim's Park, Tea Factory visit & Dolphin's Nose viewpoint.",
            List.of("Ooty Toy Train info", "Best time for Ooty", "Weekend trips from Bangalore", "Ooty budget")
        ),
        new DestinationGuide(
            "Pondicherry",
            List.of("pondicherry", "puducherry", "pondy", "white town", "auroville", "promenade beach", "paradise beach"),
            "French-colonial coastal charm, pastel streets & tranquil Auroville",
            "Puducherry blends mustard-yellow French villas and bougainvillea-draped streets in White Town with serene beaches, soulful cafes, and the experimental township of Auroville.",
            "**October to March** offers pleasant coastal breezes (22°C–30°C).",
            "**Budget:** ₹1,500–₹2,800/day | **Boutique French Villas:** ₹4,500–₹9,000/day.",
            "**By Road:** ~3 hrs from Chennai (ECR coastal highway) or ~5.5 hrs from Bengaluru. **By Air:** Pondicherry (PNY) or Chennai (MAA).",
            "• White Town heritage walk & Rock/Promenade Beach\n• Sri Aurobindo Ashram & Immaculate Conception Cathedral\n• Auroville & Matrimandir viewpoint\n• Paradise Beach (via Chunnambar boat) & Serenity Beach",
            "Wood-fired French croissants & crepes, Pondy Fish Curry, Tamil filter coffee, and artisan gelato.",
            "**2-Day Pondicherry Plan:**\n• **Day 1:** White Town morning walk, Aurobindo Ashram, French cafe lunch, sunset on Promenade Beach.\n• **Day 2:** Morning at Auroville & Matrimandir, afternoon boat to Paradise Beach.",
            List.of("Best time for Pondicherry", "Pondicherry food", "How to reach Pondicherry", "Pondicherry budget")
        ),
        new DestinationGuide(
            "Shimla",
            List.of("shimla", "kufri", "mall road shimla", "jakhoo", "kalka shimla"),
            "Historic Himalayan summer capital with toy train & pine ridges",
            "Shimla charms visitors with colonial-era architecture along The Ridge, the UNESCO Kalka–Shimla Toy Train through 100+ tunnels, Jakhoo Temple, and snowy winter vistas at nearby Kufri.",
            "**March to June** for cool summers; **December to February** for snowfall.",
            "**Budget:** ₹1,800–₹3,200/day | **Mid-range:** ₹4,500–₹8,500/day.",
            "**By Rail:** Kalka–Shimla Toy Train from Kalka (KLK). **By Road:** ~7 hrs from Delhi or 3.5 hrs from Chandigarh.",
            "• The Ridge & Christ Church\n• Mall Road & Lakkar Bazaar\n• Jakhoo Hill Temple\n• Kufri & Mashobra pine forests",
            "Himachali Dham, Siddu (steamed stuffed bread), Chana Madra, and hot momos on Mall Road.",
            "**2-Day Shimla Plan:**\n• **Day 1:** Mall Road, Christ Church, The Ridge, Jakhoo Temple.\n• **Day 2:** Day trip to Kufri & Mashobra, sunset coffee at Scandal Point.",
            List.of("Shimla vs Manali", "Best time for snowfall in Shimla", "How to reach Shimla", "Shimla budget")
        ),
        new DestinationGuide(
            "Darjeeling",
            List.of("darjeeling", "tiger hill", "batasia loop", "kalimpong", "tea gardens darjeeling"),
            "Misty Himalayan tea hills & views of Kanchenjunga",
            "Darjeeling in West Bengal is famous for world-renowned first-flush tea estates, golden sunrises over Mount Kanchenjunga from Tiger Hill, and the UNESCO Darjeeling Himalayan Railway.",
            "**March to May** (rhododendrons & clear peaks) and **October to December** (crisp mountain views).",
            "**Budget:** ₹1,500–₹2,800/day | **Mid-range:** ₹4,000–₹7,500/day.",
            "**By Air:** Bagdogra (IXB, ~3 hrs drive). **By Rail:** New Jalpaiguri (NJP, ~3 hrs drive) + iconic Toy Train.",
            "• Tiger Hill sunrise (Kanchenjunga)\n• Batasia Loop & Ghoom Monastery\n• Happy Valley Tea Estate\n• Padmaja Naidu Himalayan Zoological Park & Mall Road",
            "Steaming Tibetan Momos, Thukpa noodle soup, Darjeeling Orthodox Tea, and Aloo Dum.",
            "**2-Day Darjeeling Plan:**\n• **Day 1:** 4 AM Tiger Hill sunrise, Ghoom Monastery, Batasia Loop, Happy Valley Tea Estate.\n• **Day 2:** Himalayan Mountaineering Institute, Zoo, Peace Pagoda, shopping at Chowrasta.",
            List.of("Best time for Darjeeling", "How to reach Darjeeling", "Darjeeling food", "Darjeeling budget")
        ),
        new DestinationGuide(
            "Kashmir",
            List.of("kashmir", "srinagar", "gulmarg", "pahalgam", "dal lake", "sonmarg", "shikara"),
            "Paradise on Earth: Dal Lake houseboats, alpine meadows & snowy peaks",
            "Kashmir enchants with wooden shikaras gliding across Srinagar's Dal Lake, terraced Mughal Gardens, the Gulmarg Gondola cable car, and pine-lined valleys in Pahalgam and Sonmarg.",
            "**April to October** for tulip gardens, green meadows, and trekking; **December to February** for skiing and snow in Gulmarg.",
            "**Budget:** ₹2,500–₹4,000/day | **Mid-range:** ₹5,500–₹11,000/day (includes houseboat stay).",
            "**By Air:** Sheikh ul-Alam International Airport, Srinagar (SXR). **By Road:** Jammu–Srinagar highway (NH44).",
            "• Dal Lake Shikara ride & Houseboat stay (Srinagar)\n• Nishat Bagh & Shalimar Bagh Mughal Gardens\n• Gulmarg Gondola (Phase 1 & 2)\n• Pahalgam (Betaab Valley & Aru Valley) & Sonmarg",
            "Kashmiri Wazwan, Rogan Josh, Gushtaba, Yakhni Pulao, Kashmiri Kahwa (saffron almond tea), and Noon Chai.",
            "**4-Day Kashmir Plan:**\n• **Day 1:** Srinagar Dal Lake shikara ride, Mughal Gardens, night on a houseboat.\n• **Day 2:** Gulmarg day trip & Gondola ride.\n• **Day 3:** Pahalgam (Aru & Betaab Valley).\n• **Day 4:** Old Srinagar bazaar, Hazratbal Shrine & departure.",
            List.of("Best time for Kashmir", "Kashmir budget", "Gulmarg Gondola info", "Kashmiri food")
        ),
        new DestinationGuide(
            "Andaman",
            List.of("andaman", "andamans", "havelock", "swaraj dweep", "radhanagar", "port blair", "neil island", "scuba"),
            "Turquoise coral lagoons, Radhanagar Beach & world-class scuba diving",
            "The Andaman Islands offer crystal-clear turquoise water, vibrant coral reefs, bioluminescent kayaking, and Asia's top-ranked **Radhanagar Beach** on Havelock Island.",
            "**November to May** offers calm seas for ferries, snorkeling, and scuba diving.",
            "**Budget:** ₹2,500–₹4,000/day | **Mid-range:** ₹6,000–₹11,000/day (plus ferries & diving).",
            "**By Air:** Veer Savarkar International Airport, Port Blair (IXZ) via Chennai/Kolkata/Delhi/Bengaluru. Catamaran ferries (Makruzz/Nautika) link Havelock & Neil.",
            "• Radhanagar Beach & Elephant Beach (Havelock / Swaraj Dweep)\n• Cellular Jail Light & Sound Show (Port Blair)\n• Ross Island & Neil Island (Natural Bridge)\n• Scuba diving & sea walking",
            "Fresh grilled seafood, Coconut Prawn Curry, Tandoori Red Snapper, and tropical fruit shakes.",
            "**4-Day Andaman Plan:**\n• **Day 1:** Port Blair — Corbyn's Cove & Cellular Jail evening show.\n• **Day 2:** Ferry to Havelock — sunset at Radhanagar Beach.\n• **Day 3:** Scuba diving / snorkeling at Elephant Beach.\n• **Day 4:** Neil Island Natural Bridge & return to Port Blair.",
            List.of("Best time for Andaman", "Andaman budget", "Scuba diving in Andaman", "How to reach Andaman")
        ),
        new DestinationGuide(
            "Hyderabad",
            List.of("hyderabad", "charminar", "golconda", "ramoji", "biryani", "hussain sagar"),
            "City of Pearls, Nizam palaces, Golconda Fort & world-famous Biryani",
            "Hyderabad blends centuries-old Qutb Shahi & Nizami heritage around Charminar with sleek Cyberabad tech hubs, lakeside parks, and India's most celebrated biryani.",
            "**October to February** is cool and pleasant (15°C–28°C).",
            "**Budget:** ₹1,500–₹2,800/day | **Mid-range:** ₹4,000–₹8,000/day.",
            "**By Air:** Rajiv Gandhi International Airport (HYD). **By Rail:** Secunderabad (SC) & Hyderabad Deccan (HYB).",
            "• Charminar & Laad Bazaar (bangles & pearls)\n• Golconda Fort & Chowmahalla Palace\n• Salar Jung Museum & Hussain Sagar Buddha Statue\n• Ramoji Film City",
            "Hyderabadi Dum Biryani (Paradise, Bawarchi, Shah Ghouse), Haleem, Irani Chai & Osmania Biscuits, Double Ka Meetha.",
            "**2-Day Hyderabad Plan:**\n• **Day 1:** Charminar, Chowmahalla Palace, Salar Jung Museum, Laad Bazaar.\n• **Day 2:** Golconda Fort morning, Hussain Sagar & Necklace Road evening, iconic Dum Biryani dinner.",
            List.of("Hyderabad food", "Best time for Hyderabad", "How to reach Hyderabad", "Hyderabad 2-day plan")
        ),
        new DestinationGuide(
            "Kolkata",
            List.of("kolkata", "calcutta", "victoria memorial", "howrah bridge", "park street", "durga puja"),
            "Cultural capital of India: grand colonial architecture, trams & legendary sweets",
            "Kolkata celebrates art, literature, heritage trams, Howrah Bridge riverfronts, Victoria Memorial's white marble domes, and unbeatable Bengali cuisine and street snacks.",
            "**October to March** (especially vibrant during **Durga Puja** in October).",
            "**Budget:** ₹1,200–₹2,500/day | **Mid-range:** ₹3,500–₹7,500/day.",
            "**By Air:** Netaji Subhas Chandra Bose Airport (CCU). **By Rail:** Howrah (HWH) & Sealdah (SDAH).",
            "• Victoria Memorial & St. Paul's Cathedral\n• Howrah Bridge & Prinsep Ghat\n• Dakshineswar Kali Temple & Belur Math\n• Park Street & Indian Museum",
            "Phuchka (Kolkata pani puri), Kathi Rolls, Kosha Mangsho, Macher Jhol, Roshogolla, Mishti Doi & Sandesh.",
            "**2-Day Kolkata Plan:**\n• **Day 1:** Victoria Memorial, Indian Museum, Park Street dinner.\n• **Day 2:** Dakshineswar Temple, Howrah Bridge ferry ride, Kumartuli artisan quarter, sunset at Prinsep Ghat.",
            List.of("Kolkata food", "Best time for Kolkata", "Durga Puja in Kolkata", "How to reach Kolkata")
        ),
        new DestinationGuide(
            "Amritsar",
            List.of("amritsar", "golden temple", "harmandir sahib", "wagah border", "jallianwala bagh", "punjab"),
            "Spiritual heart of Sikhism, Golden Temple langar & Wagah Border ceremony",
            "Amritsar is home to the breathtaking gold-gilded Harmandir Sahib (Golden Temple), where 100,000+ visitors share free community meals daily, plus Jallianwala Bagh and the high-energy Wagah Border retreat.",
            "**November to March** offers crisp, sunny days.",
            "**Budget:** ₹1,200–₹2,200/day | **Mid-range:** ₹3,000–₹6,000/day.",
            "**By Air:** Sri Guru Ram Dass Jee Airport (ATQ). **By Rail:** Amritsar Junction (ASR, 6 hrs from Delhi via Shatabdi).",
            "• Golden Temple (visit both at dawn and illuminated at night)\n• Jallianwala Bagh & Partition Museum\n• Attari-Wagah Border Beating Retreat Ceremony (4:30 PM)",
            "Amritsari Kulcha with Chole, Butter Chicken, Makki di Roti & Sarson da Saag, and thick Punjabi Lassi.",
            "**1-Day Amritsar Plan:**\n• **Morning:** Golden Temple & Langar Hall, Jallianwala Bagh.\n• **Afternoon:** Partition Museum & Amritsari Kulcha lunch.\n• **4:00 PM:** Wagah Border ceremony, night return to illuminated Golden Temple.",
            List.of("Golden Temple tips", "Amritsar food", "Best time for Amritsar", "How to reach Amritsar")
        ),
        new DestinationGuide(
            "Meghalaya",
            List.of("meghalaya", "shillong", "cherrapunji", "sohra", "dawki", "living root bridge", "mawlynnong"),
            "Abode of Clouds: Living Root Bridges, crystal Dawki river & misty canyons",
            "Meghalaya in Northeast India offers surreal double-decker Living Root Bridges in Nongriat, crystal-clear emerald waters at Dawki (Umngot River), Mawlynnong (Asia's cleanest village), and towering waterfalls.",
            "**October to May** (for crystal-clear Dawki river & pleasant treks); **June–September** for dramatic monsoon waterfalls.",
            "**Budget:** ₹2,000–₹3,500/day | **Mid-range:** ₹4,500–₹8,500/day.",
            "**By Air/Rail:** Fly into Guwahati (GAU) or Shillong (SHL), then 3-hour scenic cab ride from Guwahati to Shillong.",
            "• Double-Decker Living Root Bridge (Nongriat trek, ~3,500 steps)\n• Umngot River boating at Dawki & Mawlynnong\n• Nohkalikai Falls & Seven Sisters Falls (Cherrapunji)\n• Laitlum Canyons & Umiam Lake",
            "Jadoh (spiced rice & meat), Dohneiiong (pork with black sesame), Tungrymbai, and Khasi bamboo shoot dishes.",
            "**3-Day Meghalaya Plan:**\n• **Day 1:** Guwahati to Shillong via Umiam Lake, Police Bazaar & Laitlum Canyons.\n• **Day 2:** Cherrapunji — Nohkalikai Falls, Mawsmai Cave, Wei Sawdong.\n• **Day 3:** Dawki glass-boat ride & Mawlynnong living root bridge.",
            List.of("Best time for Meghalaya", "Meghalaya budget", "How to reach Meghalaya", "Living Root Bridge trek tips")
        )
    );

    public static final List<PracticalTopic> PRACTICAL_TOPICS = List.of(
        new PracticalTopic(
            "visa",
            List.of("visa", "e-visa", "evisa", "passport", "immigration", "foreigner", "entry requirement"),
            "India Tourist Visa & e-Visa Guide",
            "### India Tourist Visa & Entry Essentials\n" +
            "• **e-Visa:** Citizens of 160+ countries can apply online at the official portal (`indianvisaonline.gov.in`) for 30-day, 1-year, or 5-year tourist e-Visas.\n" +
            "• **Passport Validity:** Must be valid for at least **6 months** from arrival with **2 blank pages**.\n" +
            "• **Arrival Tips:** Carry a printed copy of your e-Visa ETA and hotel booking address for immigration.",
            List.of("SIM card for tourists in India", "Currency & UPI payments", "Best time to visit India", "Safety tips in India")
        ),
        new PracticalTopic(
            "currency_upi",
            List.of("upi", "currency", "money", "rupee", "inr", "cash", "atm", "card", "exchange", "forex", "payment"),
            "Currency, ATMs & UPI Payments for Tourists",
            "### Money, Cards & UPI in India\n" +
            "• **Currency:** Indian Rupee (**₹ INR**). Keep ₹500 and ₹100/₹200 notes handy for autos, small shops, and tips.\n" +
            "• **UPI for Foreigners:** International travelers from G20 / supported countries can enable **UPI One World** wallets at major airports (Delhi, Mumbai, Bengaluru) to scan QR codes everywhere.\n" +
            "• **Cards & ATMs:** Visa/Mastercard work widely in hotels, malls, and restaurants; notify your bank before travel and withdraw from bank ATMs (HDFC, ICICI, SBI).",
            List.of("SIM card for tourists in India", "India budget tips", "Visa requirements", "Emergency numbers in India")
        ),
        new PracticalTopic(
            "sim_internet",
            List.of("sim", "esim", "internet", "wifi", "mobile data", "airtel", "jio", "network"),
            "SIM Cards & Mobile Data in India",
            "### Getting a SIM / eSIM in India\n" +
            "• **Top Providers:** **Airtel** and **Jio** have the widest 4G/5G coverage (including Ladakh & hill stations — Jio/Airtel postpaid works best in Kashmir/Ladakh).\n" +
            "• **Airport Counters:** Pick up a tourist SIM right at Delhi, Mumbai, or Bengaluru arrival halls using your passport & e-Visa.\n" +
            "• **eSIM Option:** Travel eSIMs (Airalo, Holafly) work out-of-the-box if your phone is unlocked and you only need data (note: local Indian apps/OTP often require an Indian +91 number).",
            List.of("Currency & UPI payments", "Train booking IRCTC", "Best time to visit India", "Emergency numbers")
        ),
        new PracticalTopic(
            "trains_transport",
            List.of("train", "trains", "irctc", "railway", "metro", "bus", "uber", "ola", "transport", "cab", "auto"),
            "Trains, Metro & Local Transport in India",
            "### Getting Around India\n" +
            "• **Trains:** Book via **IRCTC** (or partner apps like ConfirmTkt / MakeMyTrip / 12Go for foreign cards). Look for **Vande Bharat Express**, **Shatabdi**, or **1AC / 2AC / 3AC** classes for comfort.\n" +
            "• **Flights:** IndiGo, Air India, and Akasa Air connect major cities cheaply when booked 2–4 weeks ahead.\n" +
            "• **City Transit:** Metro systems in Delhi, Mumbai, Bengaluru, Jaipur, Kolkata, Chennai & Hyderabad are fast and cheap. Use **Uber / Ola / Namma Yatri** for fixed-fare cabs and autos.",
            List.of("Golden Triangle Tour", "Best time to visit India", "Safety tips in India", "Currency & UPI payments")
        ),
        new PracticalTopic(
            "safety_emergency",
            List.of("safe", "safety", "solo", "female", "scam", "emergency", "police", "ambulance", "helpline", "hospital"),
            "Travel Safety & Emergency Helplines in India",
            "### Safety Tips & Emergency Numbers in India\n" +
            "• **Emergency Helplines:**\n" +
            "  - **112:** All-in-One National Emergency (Police / Fire / Medical)\n" +
            "  - **1363:** Incredible India 24×7 Multilingual Tourist Helpline\n" +
            "  - **1091:** Women Helpline | **108:** Ambulance | **139:** Railway Helpline\n" +
            "• **Smart Precautions:** Drink only sealed bottled/filtered water, use Uber/Ola or prepaid airport taxi booths, stick to busy well-lit areas at night, and avoid unsolicited 'tour guides' near major stations.",
            List.of("India food & water safety", "Best time to visit India", "SIM card for tourists", "Temple dress code")
        ),
        new PracticalTopic(
            "best_time_india",
            List.of("best time", "season", "weather", "monsoon", "winter", "summer", "climate", "when to visit"),
            "Best Time to Visit India (Season Guide)",
            "### When to Visit India\n" +
            "• **October – March (Peak & Pleasant):** Best for 85% of India — Rajasthan, Delhi, Agra, Goa, Kerala, Mumbai, Varanasi, Hampi, Andaman.\n" +
            "• **April – June (Himalayan Summer):** Ideal for **Leh-Ladakh, Manali, Shimla, Kashmir, Darjeeling, Sikkim, Ooty**, and wildlife tiger spotting in Ranthambore/Bandhavgarh.\n" +
            "• **July – September (Monsoon Magic):** Lush Western Ghats (Munnar, Coorg, Lonavala), Valley of Flowers, and Ladakh (which stays in the rain shadow!).",
            List.of("Golden Triangle Tour", "Kerala Highlights Tour", "Leh-Ladakh Road Trip", "Goa travel guide")
        ),
        new PracticalTopic(
            "beaches",
            List.of("beach", "beaches", "island", "islands", "sea", "coast", "coastal", "snorkeling"),
            "Best Beaches & Islands in India",
            "### Top Beaches & Islands in India\n" +
            "• **Radhanagar Beach (Havelock, Andaman):** Turquoise water, white sand & scuba diving.\n" +
            "• **Palolem & Agonda (South Goa):** Crescent bays, kayaking & peaceful beach huts.\n" +
            "• **Varkala & Kovalam (Kerala):** Dramatic red laterite cliffs & Ayurvedic coastal stays.\n" +
            "• **Gokarna (Karnataka):** Kudle & Om Beach — relaxed alternative to Goa.\n" +
            "• **Pondicherry (Tamil Nadu):** French-colonial coastline & Promenade walks.",
            List.of("Tell me about Goa", "Tell me about Andaman", "Kerala Backwaters", "Pondicherry guide")
        ),
        new PracticalTopic(
            "hill_stations",
            List.of("hill station", "hill stations", "snow", "snowfall", "mountains", "trek", "trekking", "honeymoon"),
            "Top Hill Stations & Romantic Escapes in India",
            "### Best Hill Stations & Mountain Escapes\n" +
            "• **North:** **Manali**, **Shimla**, **Leh-Ladakh**, **Kashmir (Gulmarg/Pahalgam)**, **Rishikesh**.\n" +
            "• **East / Northeast:** **Darjeeling**, **Gangtok (Sikkim)**, **Shillong & Cherrapunji (Meghalaya)**.\n" +
            "• **South:** **Munnar** (tea hills), **Coorg** (coffee estates), **Ooty & Coonoor** (Nilgiri toy train).\n" +
            "• **Romantic / Honeymoon Favorites:** Udaipur, Kashmir, Andaman, Munnar + Alleppey houseboat, Coorg.",
            List.of("Tell me about Kashmir", "Tell me about Meghalaya", "Tell me about Coorg", "Manali to Leh-Ladakh")
        ),
        new PracticalTopic(
            "weekend_bangalore",
            List.of("weekend bangalore", "near bangalore", "from bangalore", "near bengaluru", "from bengaluru"),
            "Best Weekend Trips from Bengaluru",
            "### Top Weekend Getaways from Bengaluru\n" +
            "• **Nandi Hills (60 km / 1.5 hrs):** Misty sunrise viewpoints.\n" +
            "• **Mysuru (145 km / 2.5 hrs):** Royal palace & heritage markets.\n" +
            "• **Coorg (265 km / 5.5 hrs):** Coffee estates & Abbey Falls.\n" +
            "• **Ooty & Coonoor (275 km / 6 hrs):** Tea gardens & toy train.\n" +
            "• **Hampi (340 km / 6.5 hrs):** UNESCO Vijayanagara ruins.",
            List.of("Tell me about Coorg", "Tell me about Mysore", "Tell me about Ooty", "Tell me about Hampi")
        ),
        new PracticalTopic(
            "weekend_mumbai",
            List.of("weekend mumbai", "near mumbai", "from mumbai", "lonavala", "mahabaleshwar", "alibaug"),
            "Best Weekend Trips from Mumbai",
            "### Top Weekend Getaways from Mumbai\n" +
            "• **Alibaug (2 hrs by Ro-Ro ferry):** Beaches, Kolaba Fort & coastal seafood.\n" +
            "• **Lonavala & Khandala (2 hrs):** Monsoon waterfalls, Karla Caves & viewpoints.\n" +
            "• **Matheran (2.5 hrs):** Vehicle-free hill station with toy train.\n" +
            "• **Mahabaleshwar (5 hrs):** Strawberry farms & Sahyadri valley views.\n" +
            "• **Goa (1 hr flight / overnight train):** Beaches & heritage.",
            List.of("Tell me about Goa", "Tell me about Mumbai", "Find hotels in Mumbai", "Best time for Mumbai")
        ),
        new PracticalTopic(
            "weekend_delhi",
            List.of("weekend delhi", "near delhi", "from delhi", "weekend getaways delhi"),
            "Best Weekend Trips from Delhi",
            "### Top Weekend Getaways from Delhi\n" +
            "• **Agra (3 hrs via Yamuna Expressway):** Taj Mahal & Agra Fort.\n" +
            "• **Jaipur (4.5 hrs):** Pink City forts & bazaars.\n" +
            "• **Rishikesh & Haridwar (5.5 hrs):** Rafting, yoga & Ganga Aarti.\n" +
            "• **Jim Corbett National Park (5.5 hrs):** Tiger safari.\n" +
            "• **Shimla / Mussoorie (6–7 hrs):** Pine-covered Himalayan ridges.",
            List.of("Tell me about Agra", "Tell me about Jaipur", "Tell me about Rishikesh", "Golden Triangle Tour")
        ),
        new PracticalTopic(
            "packing",
            List.of("pack", "packing", "checklist", "luggage", "clothes", "carry", "essentials"),
            "Smart Packing Checklist for India",
            "### India Travel Packing Checklist\n" +
            "• **Clothing:** Breathable cottons + a scarf/shawl (essential for temples & mosques), light layers for AC trains or hill evenings.\n" +
            "• **Footwear:** Slip-on walking shoes/sandals (easy to remove at temples) + sturdy sneakers.\n" +
            "• **Health & Tech:** Reusable filter water bottle, electrolyte packets, hand sanitizer, sunscreen, mosquito repellent, Type C/D/M universal adapter, and power bank.",
            List.of("Temple etiquette & tips", "Safety tips in India", "Best time to visit India", "Currency & UPI payments")
        ),
        new PracticalTopic(
            "festivals",
            List.of("festival", "festivals", "diwali", "holi", "durga puja", "pushkar", "navratri", "onam"),
            "Major Indian Festivals Worth Experiencing",
            "### Iconic Festivals of India\n" +
            "• **Diwali (Oct/Nov):** Festival of Lights — dazzling in Varanasi, Jaipur & Udaipur.\n" +
            "• **Holi (March):** Festival of Colors — famous in Mathura, Vrindavan, Jaipur & Pushkar.\n" +
            "• **Durga Puja (October):** Massive artistic pandals & street celebrations in **Kolkata**.\n" +
            "• **Pushkar Camel Fair (Nov):** Desert cultural spectacle in Rajasthan.\n" +
            "• **Onam (Aug/Sept):** Snake-boat races & grand Sadya feasts in **Kerala**.",
            List.of("Tell me about Varanasi", "Tell me about Kolkata", "Tell me about Jaipur", "Kerala Highlights Tour")
        )
    );
}
