package guide.pose

import guide.pose.CollectionType.*
import guide.pose.Style.*

// Source pixels. For each row: crop bounds, then pairs for shoulders, elbows,
// wrists, hips, knees and ankles. Pairs follow body sides, even when legs cross.
private val originals = listOf(
    pose(Sheet.Original, Female, Sitting, "Soft Lean","Sit sideways and cross one knee",19,50,435,600,
        147,183,242,189,132,275,268,274,99,371,288,280,175,347,217,353,304,309,288,357,368,461,306,532),
    pose(Sheet.Original, Female, Leaning, "Rail Lean","Rest both hands on a rail and cross your ankles",438,1,812,607,
        566,109,670,109,546,192,700,194,506,261,743,261,602,252,663,252,645,381,633,381,686,543,611,543),
    pose(Sheet.Original, Female, Standing, "Cozy Cross","Fold your arms and shift your weight",945,1,1185,607,
        991,113,1091,110,993,169,1100,168,1092,149,1007,147,993,254,1052,250,1001,377,1084,376,1010,546,1141,546),
    pose(Sheet.Original, Male, Standing, "Strong Stance","Rest both hands on your hips",65,611,372,1248,
        151,741,284,742,99,807,339,806,148,874,290,872,183,908,253,908,163,1035,273,1034,128,1191,303,1192),
    pose(Sheet.Original, Male, Standing, "Neck Tilt","Touch your neck and soften one knee",489,610,738,1248,
        561,737,678,747,551,757,698,832,604,703,709,922,588,901,649,901,566,1036,657,1037,540,1188,660,1190),
    pose(Sheet.Original, Male, Walking, "Easy Stride","Step forward with relaxed shoulders",917,608,1151,1249,
        973,742,1096,746,948,832,1114,836,943,901,1125,924,1001,900,1069,904,1001,1025,1047,1015,1009,1156,1035,1190)
)

private val fsit = listOf(
    pose(Sheet.Fsit, Female, Sitting, "Side Saddle", "Angle both knees and fold your hands on top",
        96, 3, 268, 548,
        130,139,243,138,  144,219,234,219,  195,276,220,275,  145,302,212,299,  204,315,244,316,  128,472,157,470),
    pose(Sheet.Fsit, Female, Sitting, "Daydream", "Lean forward and rest your cheek on one palm",
        453, 37, 665, 529,
        483,155,597,140,  522,243,620,232,  529,145,539,251,  516,280,608,279,  501,279,615,273,  475,454,640,456),
    pose(Sheet.Fsit, Female, Sitting, "Patio Break", "Lean back on one palm and cross one leg high",
        722, 5, 1137, 552,
        955,135,1067,117,  911,201,1060,214,  860,188,1071,318,  933,294,985,288,  873,303,855,224,  872,475,790,366),
    pose(Sheet.Fsit, Female, Sitting, "Hello There", "Raise one knee and wave next to your face",
        1227, 1, 1496, 552,
        1316,119,1392,105,  1273,165,1414,188,  1286,96,1457,273,  1344,247,1407,257,  1252,194,1320,320,  1265,338,1314,478),
    pose(Sheet.Fsit, Female, Floor, "Lotus", "Sit cross-legged and relax your hands on your knees",
        12, 592, 383, 1017,
        119,740,260,737,  108,844,275,838,  62,887,329,881,  147,906,236,907,  50,919,333,915,  221,994,164,991),
    pose(Sheet.Fsit, Female, Floor, "Tucked In", "Hug both knees and tilt your head gently",
        464, 598, 681, 1017,
        506,718,651,719,  490,799,643,802,  545,844,577,858,  524,908,614,905,  541,756,598,758,  542,957,582,957),
    pose(Sheet.Fsit, Female, Floor, "Sun Deck", "Prop yourself up and drape one arm over a knee",
        756, 556, 1157, 1021,
        890,681,980,680,  871,779,1080,683,  826,883,1018,702,  911,852,963,845,  998,841,1065,720,  1045,968,1103,873),
    pose(Sheet.Fsit, Female, Floor, "On Heels", "Sit on your heels and turn your shoulders slightly",
        1216, 558, 1525, 1017,
        1314,705,1366,691,  1290,809,1339,820,  1254,919,1291,925,  1379,888,1431,901,  1259,959,1300,979,  1445,951,1463,968),
)

private val msit = listOf(
    pose(Sheet.Msit, Male, Sitting, "Composed", "Angle your shins together and overlap your hands",
        105, 5, 281, 511,
        132,148,253,146,  135,229,257,226,  188,271,228,272,  161,297,222,294,  207,309,249,305,  161,443,189,446),
    pose(Sheet.Msit, Male, Sitting, "The Thinker", "Spread your feet and prop your chin on a fist",
        440, 37, 717, 508,
        492,157,622,146,  503,246,657,236,  536,163,573,285,  523,280,627,282,  494,285,665,282,  481,443,670,445),
    pose(Sheet.Msit, Male, Sitting, "Figure Four", "Rest an ankle above the opposite knee and lean back",
        806, 11, 1145, 511,
        933,140,1051,136,  880,188,1066,214,  865,203,1082,303,  942,286,1000,293,  833,227,944,302,  967,286,893,446),
    pose(Sheet.Msit, Male, Sitting, "High Five", "Set one foot up and lift the opposite hand",
        1217, 5, 1492, 513,
        1300,113,1412,127,  1251,138,1452,177,  1321,158,1454,110,  1310,252,1365,257,  1257,179,1378,298,  1257,295,1342,435),
    pose(Sheet.Msit, Male, Floor, "Grounded", "Sit cross-legged with your hands on your knees",
        37, 575, 366, 995,
        127,728,269,731,  88,808,312,809,  60,838,339,837,  146,905,246,903,  74,889,325,887,  225,961,173,961),
    pose(Sheet.Msit, Male, Floor, "Knee Hold", "Pull your knees in and cross your wrists",
        469, 568, 693, 1007,
        500,706,654,700,  510,782,656,782,  571,803,589,820,  521,884,627,884,  553,746,607,745,  559,928,599,927),
    pose(Sheet.Msit, Male, Floor, "Step Rest", "Sit on a step with one knee up and one palm behind",
        796, 534, 1128, 1019,
        904,649,1026,653,  849,668,1046,749,  913,686,1067,839,  905,811,974,813,  853,707,972,827,  841,849,927,952),
    pose(Sheet.Msit, Male, Floor, "Quiet Kneel", "Kneel at an angle with both hands on your thighs",
        1199, 545, 1477, 999,
        1276,697,1350,687,  1278,787,1370,796,  1339,890,1431,879,  1287,872,1343,861,  1342,953,1437,943,  1245,947,1300,940),
)

private val flean = listOf(
    pose(Sheet.Flean, Female, Leaning, "Window Seat", "Stand and lean on a low ledge with one hand",
        59, 0, 303, 521,
        136,102,209,98,  128,165,260,129,  112,246,265,160,  218,220,266,209,  266,324,260,336,  197,448,228,480),
    pose(Sheet.Flean, Female, Leaning, "Balcony", "Rest both elbows on a rail and cross your legs",
        421, 4, 672, 521,
        503,103,590,104,  440,122,651,122,  471,134,624,136,  521,220,569,220,  555,331,547,330,  586,476,524,474),
    pose(Sheet.Flean, Female, Leaning, "Doorway", "Reach up a door frame and touch your cheek",
        803, 0, 1031, 518,
        850,117,920,114,  874,155,975,82,  880,94,1016,46,  836,225,883,233,  836,336,857,338,  862,477,847,479),
    pose(Sheet.Flean, Female, Leaning, "Lounge", "Rest a raised elbow on a wall and tilt your head",
        1126, 10, 1360, 523,
        1202,104,1281,91,  1172,170,1342,54,  1144,230,1297,51,  1176,215,1225,222,  1170,338,1190,338,  1186,480,1164,482),
    pose(Sheet.Flean, Female, Leaning, "Wallflower", "Lean a shoulder on the wall and bend one leg back",
        104, 548, 261, 1072,
        122,646,192,644,  144,709,214,695,  177,773,163,707,  139,778,182,770,  151,891,237,852,  166,1025,134,918),
    pose(Sheet.Flean, Female, Leaning, "Knee Brace", "Lean forward and rest your hands above your knees",
        445, 570, 631, 1071,
        468,673,555,660,  498,743,563,744,  517,817,573,816,  543,753,599,747,  516,864,578,865,  481,1026,589,1028),
    pose(Sheet.Flean, Female, Leaning, "Café Lean", "Lean an elbow on a table and rest your chin",
        749, 548, 982, 1073,
        842,642,918,651,  803,696,966,668,  772,760,929,620,  803,766,854,770,  811,876,831,872,  840,1031,775,1005),
    pose(Sheet.Flean, Female, Leaning, "Long Line", "Brace one palm on a wall with your other hand at your hip",
        1100, 552, 1419, 1068,
        1189,646,1273,648,  1119,677,1341,636,  1145,725,1405,628,  1158,771,1211,767,  1138,877,1247,888,  1128,1023,1302,1027),
)

private val mlean = listOf(
    pose(Sheet.Mlean, Male, Leaning, "City Corner", "Rest your shoulder against a wall and fold your arms",
        83, 0, 245, 528,
        107,111,206,106,  115,168,214,157,  192,159,146,153,  147,235,193,230,  151,351,187,355,  216,446,174,475),
    pose(Sheet.Mlean, Male, Leaning, "Bar Rest", "Rest one elbow high and put the other hand on your hip",
        415, 0, 681, 532,
        489,105,593,94,  438,155,657,91,  467,212,646,106,  508,236,557,239,  496,347,579,347,  484,478,607,478),
    pose(Sheet.Mlean, Male, Leaning, "Wall Kick", "Lean back and put one foot flat on the wall",
        803, 0, 1000, 529,
        901,105,945,109,  884,165,959,169,  875,221,910,223,  875,244,921,245,  828,338,895,356,  934,370,878,478),
    pose(Sheet.Mlean, Male, Leaning, "Door Frame", "Place one palm overhead and cross your ankles",
        1133, 0, 1374, 527,
        1227,99,1328,113,  1178,82,1355,173,  1149,55,1346,224,  1267,239,1317,238,  1261,356,1306,350,  1285,450,1288,477),
    pose(Sheet.Mlean, Male, Leaning, "Overlook", "Lean on a railing and loosely overlap your wrists",
        88, 554, 275, 1086,
        130,650,231,649,  119,726,243,723,  165,729,204,730,  154,764,204,766,  138,881,211,880,  126,1018,220,1019),
    pose(Sheet.Mlean, Male, Leaning, "Back Rail", "Lean back on both hands and relax one knee",
        377, 547, 682, 1074,
        482,636,581,639,  457,712,603,711,  432,788,626,791,  516,765,563,766,  466,876,550,879,  519,981,530,1018),
    pose(Sheet.Mlean, Male, Leaning, "Side Push", "Place one palm on a wall and cross your feet",
        712, 548, 1069, 1071,
        803,646,909,648,  767,702,973,648,  758,762,1050,642,  779,774,832,785,  770,886,813,893,  765,1016,740,983),
    pose(Sheet.Mlean, Male, Standing, "Watch Check", "Look down to adjust one cuff with feet apart",
        1135, 552, 1396, 1071,
        1213,646,1308,635,  1209,720,1330,703,  1269,745,1306,752,  1227,772,1288,773,  1205,884,1319,889,  1173,1016,1350,1016),
)

private val fstreet = listOf(
    pose(Sheet.Fstreet, Female, Standing, "Quiet Poise", "Clasp your hands behind you and tilt your head",
        116, 4, 241, 529,
        134,101,219,103,  136,169,214,171,  155,220,193,220,  164,222,207,222,  196,332,193,330,  145,455,183,475),
    pose(Sheet.Fstreet, Female, Standing, "Crown", "Hold a camera above your head with elbows wide",
        424, 0, 651, 529,
        493,100,584,101,  442,58,630,57,  503,29,570,26,  513,226,559,226,  526,336,545,335,  521,474,546,474),
    pose(Sheet.Fstreet, Female, Leaning, "Viewfinder", "Rest one elbow on a chair and frame one eye",
        791, 7, 1045, 527,
        862,110,955,107,  810,106,960,179,  868,56,1012,185,  865,222,914,222,  878,334,870,339,  908,474,847,469),
    pose(Sheet.Fstreet, Female, Standing, "Counterbalance", "Lift one leg sideways and extend the opposite arm",
        1045, 5, 1446, 527,
        1206,108,1285,102,  1173,173,1345,82,  1140,234,1397,71,  1217,216,1260,222,  1202,287,1247,337,  1089,376,1234,477),
    pose(Sheet.Fstreet, Female, Standing, "Earring", "Touch one ear and support that elbow",
        131, 550, 269, 1081,
        160,650,249,648,  164,690,239,707,  172,631,171,705,  166,777,218,774,  191,888,198,888,  201,1026,163,1020),
    pose(Sheet.Fstreet, Female, Standing, "Bloom", "Cup your chin with palms open and elbows together",
        476, 549, 607, 1080,
        497,649,583,650,  526,699,553,698,  530,632,552,633,  516,774,565,774,  528,884,552,885,  524,1026,551,1026),
    pose(Sheet.Fstreet, Female, Walking, "Runway", "Walk toward the camera with one hand on your hip",
        752, 552, 982, 1081,
        832,658,921,652,  810,734,965,698,  779,788,928,749,  850,772,899,775,  862,890,884,883,  871,1030,888,993),
    pose(Sheet.Fstreet, Female, Walking, "Side Step", "Walk across the frame and turn your face toward the lens",
        1106, 553, 1399, 1071,
        1213,654,1261,655,  1180,725,1273,730,  1158,785,1338,758,  1228,776,1250,772,  1175,891,1294,887,  1136,1014,1343,1024),
)

private val mstreet = listOf(
    pose(Sheet.Mstreet, Male, Standing, "Off Duty", "Put both hands in your pockets and shift your weight",
        75, 2, 322, 527,
        173,109,284,111,  151,177,302,175,  175,233,289,232,  201,246,257,246,  163,372,246,366,  122,483,235,483),
    pose(Sheet.Mstreet, Male, Standing, "Hand in Pocket", "Rest one hand behind your head and cross your legs",
        456, 11, 651, 524,
        505,99,606,125,  478,48,634,180,  529,47,623,239,  539,253,589,255,  548,359,575,365,  606,452,548,484),
    pose(Sheet.Mstreet, Male, Standing, "Look Away", "Cross your ankles and look past the camera",
        800, 5, 984, 523,
        835,114,942,109,  818,183,965,180,  842,236,950,236,  867,252,926,250,  874,361,916,357,  895,482,845,455),
    pose(Sheet.Mstreet, Male, Standing, "Arms Crossed", "Fold your arms with feet wider than your shoulders",
        1119, 0, 1344, 528,
        1182,106,1277,105,  1182,152,1281,140,  1257,135,1213,134,  1205,245,1253,245,  1176,362,1281,363,  1155,485,1305,484),
    pose(Sheet.Mstreet, Male, Standing, "Look Down", "Run a hand through your hair and lower your chin",
        75, 550, 327, 1078,
        161,644,263,652,  125,644,305,705,  161,581,278,765,  180,790,238,790,  149,898,229,917,  115,1036,227,1038),
    pose(Sheet.Mstreet, Male, Standing, "Over Shoulder", "Turn your back and look over one shoulder",
        457, 547, 636, 1073,
        488,658,556,653,  477,723,575,723,  503,775,603,778,  516,796,574,790,  491,914,562,922,  478,1033,573,1035),
    pose(Sheet.Mstreet, Male, Walking, "Pocket Walk", "Take a step toward the lens with one hand in a pocket",
        784, 546, 979, 1078,
        830,658,940,654,  813,729,963,724,  798,805,943,783,  853,794,904,791,  864,893,891,904,  881,1036,877,987),
    pose(Sheet.Mstreet, Male, Walking, "Chin Up", "Take a long step in profile with your chin lifted",
        1099, 547, 1415, 1073,
        1212,658,1234,654,  1173,737,1261,719,  1150,805,1308,777,  1215,792,1246,792,  1182,900,1291,899,  1128,1023,1345,1022),
)

private val fstudio = listOf(
    pose(Sheet.Fstudio, Female, Sitting, "Chin Rest", "Face the chair back and rest your chin in both hands",
        42, 13, 322, 536,
        182,133,292,135,  220,188,253,188,  227,107,247,105,  161,282,223,295,  196,313,231,322,  92,454,120,462),
    pose(Sheet.Fstudio, Female, Sitting, "Page Turn", "Hold a magazine at chin height and cross a knee",
        434, 16, 632, 543,
        462,147,588,141,  463,242,592,241,  463,176,597,176,  489,301,565,300,  516,312,542,261,  507,475,593,447),
    pose(Sheet.Fstudio, Female, Sitting, "Sky Shot", "Sit sideways and raise a camera above your head",
        671, 9, 1057, 542,
        902,171,979,187,  846,117,1004,267,  816,61,1032,342,  912,325,948,318,  841,331,839,298,  830,487,741,389),
    pose(Sheet.Fstudio, Female, Leaning, "Photo Booth", "Hold the chair back and raise a camera to your cheek",
        1112, 2, 1410, 532,
        1176,97,1262,92,  1180,144,1284,165,  1187,80,1311,229,  1163,214,1213,215,  1179,345,1191,343,  1199,475,1135,477),
    pose(Sheet.Fstudio, Female, Sitting, "High Stool", "Grip the stool on both sides and cross one knee",
        81, 543, 289, 1084,
        141,639,239,639,  137,721,244,721,  110,806,256,812,  158,796,210,794,  174,789,199,832,  212,970,193,1020),
    pose(Sheet.Fstudio, Female, Sitting, "Close Hold", "Hug one knee on a sturdy chair and relax your shoulders",
        424, 549, 621, 1084,
        467,677,577,674,  477,742,571,741,  513,763,552,757,  489,828,555,831,  537,707,574,840,  526,869,544,1027),
    pose(Sheet.Fstudio, Female, Sitting, "Side Glance", "Sit sideways and hook one arm over the backrest",
        691, 548, 1043, 1078,
        886,667,947,666,  897,762,1025,699,  903,855,956,719,  944,831,924,831,  786,840,813,842,  746,1014,802,979),
    pose(Sheet.Fstudio, Female, Floor, "One Knee", "Kneel on one knee and touch your temple",
        1078, 567, 1432, 1059,
        1192,696,1277,715,  1229,805,1336,761,  1273,917,1322,658,  1177,897,1227,868,  1270,1016,1360,805,  1148,1008,1358,1000),
)

private val mstudio = listOf(
    pose(Sheet.Mstudio, Male, Sitting, "Chair Forward", "Lean forward on a chair and clasp your hands loosely",
        13, 16, 404, 500,
        143,132,281,133,  113,216,309,212,  186,263,241,263,  165,255,256,255,  100,265,326,268,  75,432,345,434),
    pose(Sheet.Mstudio, Male, Floor, "Floor Pause", "Prop your head on a raised knee and extend your other foot",
        428, 53, 758, 516,
        503,203,680,209,  470,184,705,319,  520,111,633,362,  551,386,635,394,  483,243,689,391,  482,423,671,457),
    pose(Sheet.Mstudio, Male, Sitting, "Backrest", "Straddle a chair and rest one elbow on the backrest",
        779, 11, 1147, 507,
        913,124,1038,132,  891,164,1032,161,  973,181,1009,83,  914,270,1009,271,  843,287,1083,291,  840,439,1087,444),
    pose(Sheet.Mstudio, Male, Sitting, "Bar Stool", "Set one foot on a stool rung and look up",
        1203, 3, 1463, 513,
        1274,109,1377,101,  1252,182,1414,151,  1240,261,1377,177,  1309,226,1361,224,  1277,315,1434,188,  1235,450,1380,290),
    pose(Sheet.Mstudio, Male, Leaning, "Open Chest", "Lean back lightly on a sturdy chair and lift your chin",
        64, 512, 362, 1023,
        179,612,222,612,  149,691,274,692,  123,772,295,746,  244,748,274,746,  269,859,308,856,  299,977,256,965),
    pose(Sheet.Mstudio, Male, Sitting, "In Thought", "Sit sideways on a stool and bring one hand to your chin",
        439, 513, 732, 1020,
        466,626,547,634,  507,688,566,674,  562,686,548,610,  516,752,567,749,  588,838,687,741,  653,962,631,846),
    pose(Sheet.Mstudio, Male, Sitting, "The Director", "Cross a leg and rest your elbows on the chair arms",
        807, 522, 1114, 1020,
        889,633,1028,636,  831,674,1085,674,  836,686,1071,679,  926,773,985,767,  953,814,936,728,  948,949,1022,829),
    pose(Sheet.Mstudio, Male, Floor, "Low Squat", "Squat with open knees and clasp your hands in front",
        1174, 572, 1505, 1005,
        1265,702,1403,696,  1221,767,1459,765,  1299,815,1376,811,  1282,879,1383,878,  1211,822,1464,824,  1276,937,1388,943),
)

// Mix collections and compositions on the first screen. Filtering keeps the order.
val poses: List<Pose> = run {
    val women = listOf(fstudio, flean, fstreet, fsit, originals.take(3))
    val men = listOf(mstreet, mstudio, mlean, msit, originals.drop(3))
    val all = (women + men).flatten()
    val featured = listOf("Chin Rest", "Hand in Pocket", "Side Push", "Photo Booth",
        "Lotus", "Chair Forward", "Rail Lean", "Pocket Walk", "Balcony", "Floor Pause",
        "Page Turn", "Arms Crossed", "Counterbalance", "Bar Stool", "Window Seat", "Backrest")
    val rest = (0..7).flatMap { i ->
        women.indices.flatMap { j -> listOfNotNull(women[j].getOrNull(i),men[j].getOrNull(i)) }
    }
    featured.map { name -> all.single { it.name==name } } + rest.filterNot { it.name in featured }
}

fun filterPoses(collection:CollectionType?, style:Style?, query:String, saved:Set<String>?): List<Pose> {
    val terms = query.trim().lowercase().split(Regex("\\s+"))
    return poses.filter { pose ->
        (collection==null || pose.collection==collection) &&
        (style==null || pose.style==style) &&
        (saved==null || pose.name in saved) &&
        terms.all { term ->
            when(term) {
                "man","men","male","guy" -> pose.collection==CollectionType.Male
                "woman","women","female" -> pose.collection==CollectionType.Female
                else -> pose.keywords.contains(term)
            }
        }
    }
}
