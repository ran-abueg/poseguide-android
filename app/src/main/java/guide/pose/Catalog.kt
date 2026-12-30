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
        488,658,556,653,  477,723,575,723,  503,775,603,778,  516,796,574,790,  491,914,562,922,  478,1033,573,1035).copy(rearView=true),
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

// Perspective and props. The placement leaves room for the street or skyline
// above the subject. Tracking uses the joints, never the edges of a prop.
private val mprops = listOf(
    pose(Sheet.Mprops, Male, Standing, "Street Tote", "Shoot from just above eye level. Look down with your tote at your side",
        82, 5, 357, 590,
        166,121,278,111,  156,210,300,167,  153,299,282,223,  202,266,252,263,  188,395,278,381,  169,530,299,511)
        .copy(props=setOf(Prop.Handbag),angle="High angle",composition=Placement(.48f,.64f,.75f)),
    pose(Sheet.Mprops, Male, Walking, "Archway Walk", "Step back for a wide shot. Walk across the frame with your tote",
        467, 5, 788, 580,
        594,122,645,121,  573,199,651,206,  550,275,678,292,  611,266,633,269,  666,371,583,374,  715,511,511,512)
        .copy(props=setOf(Prop.Handbag),angle="Rear three-quarter",rearView=true,composition=Placement(.51f,.70f,.56f)),
    pose(Sheet.Mprops, Male, Standing, "Mirror Check", "Face a mirror. Hold your phone by your cheek and let the bag hang low",
        919, 5, 1142, 583,
        974,124,1087,118,  968,210,1115,160,  957,293,1101,92,  1007,270,1058,270,  1012,388,1055,390,  1017,526,1049,526)
        .copy(props=setOf(Prop.Phone,Prop.Handbag),angle="Eye level",composition=Placement(.51f,.60f,.84f)),
    pose(Sheet.Mprops, Male, Leaning, "Skyline", "Shoot up from knee height. Lift your chin and let the bag fall behind you",
        79, 605, 338, 1233,
        165,697,237,718,  145,760,251,803,  156,842,284,879,  198,840,249,840,  188,940,248,981,  149,1148,244,1150)
        .copy(props=setOf(Prop.Handbag),angle="Low angle"),
    pose(Sheet.Mprops, Male, Floor, "Beach Break", "Shoot from above. Prop yourself on one hand and check your phone",
        394, 675, 814, 1209,
        499,789,650,768,  492,874,716,816,  467,954,659,853,  553,948,633,934,  595,976,711,869,  704,1103,741,1027)
        .copy(props=setOf(Prop.Phone),angle="High angle",composition=Placement(.53f,.60f,.91f)),
    pose(Sheet.Mprops, Male, Standing, "Rain Stop", "Shoot at chest height. Hold the umbrella to one side and look away",
        850, 592, 1169, 1233,
        1011,789,1101,781,  1002,848,1112,855,  1006,812,1108,929,  1021,911,1074,916,  1030,1035,1091,1041,  1032,1164,1116,1176)
        .copy(props=setOf(Prop.Umbrella),angle="Chest level")
)

private val fprops = listOf(
    pose(Sheet.Fprops, Female, Standing, "City Carry", "Shoot slightly from above. Hook the handbag over one elbow and cross your ankles",
        56, 0, 327, 590,
        148,114,243,117,  137,183,300,175,  151,109,247,220,  174,252,223,254,  203,395,191,393,  251,547,171,541)
        .copy(props=setOf(Prop.Handbag),angle="High angle",composition=Placement(.5f,.61f,.80f)),
    pose(Sheet.Fprops, Female, Walking, "Bag Swing", "Shoot low from the side. Take a long stride and swing the handbag back",
        409, 0, 823, 590,
        572,123,622,101,  550,212,660,174,  499,273,698,249,  575,245,609,248,  658,375,544,367,  751,526,485,527)
        .copy(props=setOf(Prop.Handbag),angle="Low side angle",rearView=true,composition=Placement(.55f,.62f,.76f)),
    pose(Sheet.Fprops, Female, Standing, "Phone Tilt", "Angle your phone down in the mirror. Rest one hand on your hip and bend a knee",
        895, 0, 1156, 590,
        963,138,1092,128,  922,183,1120,195,  980,250,1115,136,  1005,284,1076,277,  1018,410,1121,400,  1036,533,1069,506)
        .copy(props=setOf(Prop.Phone),angle="High angle"),
    pose(Sheet.Fprops, Female, Leaning, "Night Lights", "Shoot up from the side. Lean forward, lift your chin and let the bag fall back",
        107, 594, 284, 1250,
        213,700,243,714,  180,780,241,817,  145,875,232,902,  165,857,206,866,  214,1003,201,998,  181,1187,203,1184)
        .copy(props=setOf(Prop.Handbag),angle="Low side angle"),
    pose(Sheet.Fprops, Female, Floor, "Selfie Seat", "Shoot from above. Fold both legs to one side and reach up with your phone",
        410, 635, 834, 1190,
        504,851,655,816,  503,935,734,809,  479,997,730,739,  567,1002,673,972,  525,1103,587,1073,  740,1139,745,1097)
        .copy(props=setOf(Prop.Phone),angle="Overhead"),
    pose(Sheet.Fprops, Female, Walking, "First Rain", "Shoot from waist height. Tilt the umbrella back and reach for the rain",
        837, 592, 1230, 1251,
        993,790,1071,787,  977,850,1119,831,  1011,817,1171,774,  1011,912,1054,916,  1060,1024,1011,1025,  1107,1180,955,1171)
        .copy(props=setOf(Prop.Umbrella),angle="Waist level")
)

private val daily = listOf(
    pose(Sheet.Fdaily, Female, Standing, "Pocket Shift", "Tuck both hands in your pockets and point one toe out",
        107, 2, 341, 528,
        150,106,234,106,  128,170,255,170,  141,214,237,219,  162,231,209,231,  161,347,237,340,  172,482,295,480),
    pose(Sheet.Fdaily, Female, Standing, "Turn Back", "Turn away, rest a hand on your hip and look back over your shoulder",
        449, 2, 610, 526,
        507,104,553,96,  470,152,567,163,  517,186,592,227,  528,225,562,227,  540,337,548,343,  567,478,501,469)
        .copy(rearView=true),
    pose(Sheet.Fdaily, Female, Standing, "Hair Sweep", "Lift a hand to your hair and bend one knee out to the side",
        800, 2, 1010, 528,
        855,100,949,109,  820,57,951,180,  880,18,951,251,  862,238,906,235,  866,341,978,332,  865,485,943,460),
    pose(Sheet.Fdaily, Female, Standing, "Open Palm", "Cross your ankles and hold one palm up at waist height",
        1112, 2, 1362, 533,
        1245,110,1329,108,  1223,172,1334,177,  1168,133,1345,241,  1257,229,1307,229,  1280,345,1296,343,  1316,486,1265,475),
    pose(Sheet.Fdaily, Female, Sitting, "Step Seat", "Sit on steps with one foot higher. Rest your cheek in your hand",
        38, 587, 300, 1068,
        156,698,245,697,  155,747,270,784,  190,679,225,821,  170,823,226,820,  140,782,264,821,  125,908,211,993),
    pose(Sheet.Fdaily, Female, Walking, "Walk Away", "Walk away from the camera and relax your shoulders",
        459, 539, 634, 1066,
        499,649,587,646,  494,714,592,716,  477,791,612,791,  521,764,568,762,  537,880,559,880,  550,1004,538,994)
        .copy(rearView=true),
    pose(Sheet.Fdaily, Female, Walking, "Mid Stride", "Walk toward the camera as you brush your hair behind one ear",
        794, 540, 973, 1077,
        844,653,925,646,  837,722,949,656,  815,794,913,602,  862,776,907,772,  874,878,902,880,  886,1017,878,991),
    pose(Sheet.Fdaily, Female, Sitting, "Off the Clock", "Cross one knee, lean back and touch your temple",
        1107, 597, 1415, 1080,
        1225,712,1321,713,  1164,744,1377,740,  1137,759,1334,672,  1226,832,1290,833,  1280,806,1267,851,  1343,950,1250,1021)
)

// Chest-up crops use shoulder centers, nose and optionally one visible wrist.
private val portraits = listOf(
    pose(Sheet.Portraits, Female, Portrait, "Soft Smile", "Tilt into your palm and soften your smile",
        32, 16, 511, 509, 99,399,446,420, 244,197, 235,343),
    pose(Sheet.Portraits, Female, Portrait, "Far Away", "Rest your chin on your knuckles and gaze past the camera",
        529, 11, 1011, 509, 596,408,946,398, 836,182, 817,390),
    pose(Sheet.Portraits, Female, Portrait, "Eyes Down", "Turn your face to the side and lower your eyes",
        1065, 11, 1528, 509, 1133,418,1462,428, 1145,247),
    pose(Sheet.Portraits, Female, Portrait, "Peace Sign", "Hold two fingers in a V beside your cheek",
        3, 513, 515, 1020, 134,924,452,933, 298,712, 93,870),
    pose(Sheet.Portraits, Male, Portrait, "Quiet Turn", "Look to one side and rest a hand just below your ear",
        518, 511, 1015, 1020, 584,910,943,933, 652,678, 824,867),
    pose(Sheet.Portraits, Male, Portrait, "Sky Gaze", "Keep your shoulders low and lift your gaze toward the sky",
        1020, 514, 1534, 1020, 1087,929,1465,924, 1325,622)
)

// Each person, from screen left to right: shoulder midpoint, hip midpoint,
// ankle midpoint and two wrists. A hidden wrist is optional at runtime.
private val together = listOf(
    pose(Sheet.Pairs, Duo, Standing, "Close to You", "Touch foreheads and hold hands low. Lift one heel behind you",
        136,5,426,482,
        188,121,185,230,182,437,236,253,235,256,
        282,136,295,239,324,385,242,252,240,254).copy(series=Series.Couple),
    pose(Sheet.Pairs, Duo, Standing, "First Dance", "Join hands above your heads. Turn under the arch with one hand on your hip",
        569,0,953,486,
        651,125,655,241,639,437,591,265,789,33,
        854,154,853,250,838,423,817,33,894,222).copy(series=Series.Couple),
    pose(Sheet.Pairs, Duo, Standing, "Flying High", "High five overhead and kick your outside heels back",
        1028,8,1492,477,
        1176,146,1161,240,1115,366,1092,231,1250,63,
        1353,148,1350,246,1405,371,1281,67,1430,236).copy(series=Series.Besties),
    pose(Sheet.Heart, Duo, Standing, "Heart to Heart", "Wrap your inside arms around each other. Make a heart with your outside arms",
        100,16,835,1630,
        337,493,329,837,264,1490,390,103,495,697,
        595,493,584,837,644,1490,447,697,541,103).copy(series=Series.Besties),
    pose(Sheet.Pairs, Duo, Standing, "Fist Bump", "Stand with feet apart and meet fists at shoulder height",
        514,543,993,1011,
        616,648,611,765,612,963,580,737,722,652,
        878,646,877,761,875,965,778,651,921,738).copy(series=Series.Bros),
    pose(Sheet.Pairs, Duo, Standing, "To the Sky", "Link shoulders and point your outside arms toward opposite corners",
        1055,516,1486,1011,
        1220,645,1208,770,1192,962,1094,564,1332,622,
        1310,647,1309,770,1334,965,1257,693,1445,562).copy(series=Series.Bros),
    pose(Sheet.Duos, Duo, Standing, "Side by Side", "Stand close. Rest a head on a shoulder and cross the outside foot",
        106,1,364,497,
        202,98,201,220,185,451,154,216,314,109,
        283,133,284,225,304,446,247,212,335,250).copy(series=Series.Couple),
    pose(Sheet.Duos, Duo, Walking, "In Sync", "Hold hands in the middle and take a small step toward the camera",
        591,4,918,494,
        676,134,675,222,683,429,612,245,750,242,
        832,107,833,226,834,427,756,237,895,236).copy(series=Series.Couple),
    pose(Sheet.Duos, Duo, Standing, "Double Wave", "Lean your heads together and stretch your outside arms up",
        1107,1,1447,494,
        1238,130,1235,226,1215,445,1141,39,1346,192,
        1312,132,1318,228,1335,444,1210,189,1407,38).copy(series=Series.Besties),
    pose(Sheet.Duos, Duo, Standing, "Back to Back", "Touch shoulders, fold your arms and soften one knee",
        115,528,356,1019,
        208,633,192,739,184,971,195,674,161,669,
        273,633,286,739,280,971,325,668,297,676).copy(series=Series.Besties),
    pose(Sheet.Duos, Duo, Walking, "Catch Up", "Walk together. Turn toward each other as you talk",
        592,517,927,1016,
        683,624,684,743,676,950,637,737,732,736,
        838,623,836,737,835,950,784,669,885,729).copy(series=Series.Bros),
    pose(Sheet.Duos, Duo, Standing, "Good Company", "Link shoulders. Keep one hand in a pocket and give a thumbs-up",
        1127,519,1427,1015,
        1228,618,1222,742,1200,970,1174,732,1373,602,
        1336,628,1338,746,1343,971,1284,764,1366,669).copy(series=Series.Bros),
    pose(Sheet.Groups, Group, Standing, "Center Stage", "Sit cross-legged in the middle. Flank the stool at different angles",
        13,8,562,640,
        184,128,115,273,82,503,168,302,151,245,
        300,275,263,412,324,561,357,370,330,255,
        429,130,446,285,408,551,412,49,484,235).copy(series=Series.Trio),
    pose(Sheet.Groups, Group, Standing, "Low Key", "Squat in front. Stand wide on one side and cross ankles on the other",
        604,5,1225,623,
        796,138,758,265,735,546,773,163,745,182,
        942,319,948,470,927,570,915,432,968,430,
        1099,125,1113,265,1111,534,1049,83,1171,256).copy(series=Series.Trio),
    pose(Sheet.Groups, Group, Standing, "Cover Story", "Stagger your feet. Fold arms in front and link shoulders behind",
        21,650,582,1250,
        134,770,142,914,144,1161,94,906,213,828,
        256,808,260,941,233,1174,284,846,217,832,
        355,760,354,905,319,1169,334,690,415,749,
        468,757,470,919,490,1110,409,756,524,902).copy(series=Series.Four),
    pose(Sheet.Groups, Group, Standing, "All Together", "Lunge, stand tall, lean forward and stretch back from left to right",
        550,654,1253,1249,
        793,830,748,979,709,1174,681,704,836,990,
        940,758,910,896,932,1182,924,737,963,961,
        1013,870,1090,941,1049,1180,1027,1013,1062,1009,
        1131,764,1192,905,1143,1171,1105,713,1160,701).copy(series=Series.Four)
)

// Mix collections and compositions on the first screen. Filtering keeps the order.
val poses: List<Pose> = run {
    val groups = listOf(fprops, mprops, together, daily, portraits, fstudio, mstreet, flean, mstudio,
        fstreet, mlean, fsit, msit, originals.take(3), originals.drop(3))
    val all = groups.flatten()
    val featured = listOf("Street Tote", "Side by Side", "First Rain", "All Together",
        "Selfie Seat", "Archway Walk", "Double Wave", "Cover Story",
        "Step Seat", "Quiet Turn", "Hair Sweep", "Walk Away",
        "Chin Rest", "Hand in Pocket", "Side Push", "Photo Booth",
        "Lotus", "Chair Forward", "Rail Lean", "Pocket Walk", "Balcony", "Floor Pause",
        "Page Turn", "Arms Crossed", "Counterbalance", "Bar Stool", "Window Seat", "Backrest")
    val rest = (0 until groups.maxOf { it.size }).flatMap { i -> groups.mapNotNull { it.getOrNull(i) } }
    featured.map { name -> all.single { it.name==name } } + rest.filterNot { it.name in featured }
}

fun filterPoses(collection:CollectionType?, style:Style?, query:String, saved:Set<String>?,
                propsOnly:Boolean=false, prop:Prop?=null, series:Series?=null): List<Pose> {
    val terms = query.trim().lowercase().split(Regex("\\s+"))
    return poses.filter { pose ->
        (collection==null || pose.collection==collection) &&
        (style==null || pose.style==style) &&
        (saved==null || pose.name in saved) &&
        (!propsOnly || pose.props.isNotEmpty()) &&
        (prop==null || prop in pose.props) &&
        (series==null || pose.series==series) &&
        terms.all { term ->
            when(term) {
                "man","men","male","guy" -> pose.collection==CollectionType.Male
                "woman","women","female" -> pose.collection==CollectionType.Female
                else -> pose.keywords.contains(term)
            }
        }
    }
}
