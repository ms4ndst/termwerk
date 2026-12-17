package ohi.andre.consolelauncher.managers

/** The capitals of the countries that aren't in [Places.nordic]. From GeoNames (geonames.org), CC BY 4.0. */
internal object Capitals {
    class Capital(val position: Position, val country: String)

    val all: List<Capital> by lazy {
        TEXT.trim().lines().map { line ->
            val (name, country, latitude, longitude) = line.trim().split("|")
            Capital(Position(latitude.toDouble(), longitude.toDouble(), name), country)
        }
    }

    private const val TEXT = """
        Abu Dhabi|United Arab Emirates|24.4512|54.3970
        Abuja|Nigeria|9.0579|7.4951
        Accra|Ghana|5.5560|-0.1969
        Adamstown|Pitcairn|-25.0660|-130.1015
        Addis Ababa|Ethiopia|9.0250|38.7469
        Algiers|Algeria|36.7323|3.0875
        Alofi|Niue|-19.0529|-169.9196
        Amman|Jordan|31.9552|35.9450
        Amsterdam|The Netherlands|52.3740|4.8897
        Andorra la Vella|Andorra|42.5078|1.5211
        Ankara|Turkey|39.9199|32.8543
        Antananarivo|Madagascar|-18.9137|47.5361
        Apia|Samoa|-13.8333|-171.7667
        Ashgabat|Turkmenistan|37.9500|58.3833
        Asmara|Eritrea|15.3381|38.9318
        Astana|Kazakhstan|51.1801|71.4460
        Asunción|Paraguay|-25.2865|-57.6470
        Athens|Greece|37.9838|23.7278
        Avarua|Cook Islands|-21.2075|-159.7755
        Baghdad|Iraq|33.3406|44.4009
        Baku|Azerbaijan|40.3777|49.8920
        Bamako|Mali|12.6091|-7.9752
        Bandar Seri Begawan|Brunei|4.8903|114.9401
        Bangkok|Thailand|13.7540|100.5014
        Bangui|Central African Republic|4.3612|18.5550
        Banjul|Gambia|13.4527|-16.5780
        Basse-Terre|Guadeloupe|15.9971|-61.7321
        Basseterre|Saint Kitts and Nevis|17.2955|-62.7250
        Beijing|China|39.9075|116.3972
        Beirut|Lebanon|33.8933|35.5016
        Belgrade|Serbia|44.8040|20.4651
        Belmopan|Belize|17.2538|-88.7640
        Berlin|Germany|52.5244|13.4105
        Bern|Switzerland|46.9481|7.4474
        Bishkek|Kyrgyzstan|42.8700|74.5900
        Bissau|Guinea-Bissau|11.8636|-15.5977
        Bogotá|Colombia|4.6097|-74.0817
        Brasília|Brazil|-15.7797|-47.9297
        Bratislava|Slovakia|48.1482|17.1067
        Brazzaville|Republic of the Congo|-4.2661|15.2832
        Bridgetown|Barbados|13.1073|-59.6202
        Brussels|Belgium|50.8505|4.3488
        Bucharest|Romania|44.4323|26.1063
        Budapest|Hungary|47.4984|19.0404
        Buenos Aires|Argentina|-34.6131|-58.3772
        Cairo|Egypt|30.0626|31.2497
        Canberra|Australia|-35.2835|149.1281
        Caracas|Venezuela|10.4880|-66.8792
        Castries|Saint Lucia|13.9957|-61.0061
        Cayenne|French Guiana|4.9381|-52.3346
        Charlotte Amalie|U.S. Virgin Islands|18.3419|-64.9307
        Chisinau|Moldova|47.0090|28.8594
        Ciudad de la Paz|Equatorial Guinea|1.5925|10.8236
        Cockburn Town|Turks and Caicos Islands|21.4612|-71.1419
        Colombo|Sri Lanka|6.9355|79.8487
        Conakry|Guinea|9.5380|-13.6773
        Dakar|Senegal|14.6937|-17.4441
        Damascus|Syria|33.5102|36.2913
        Dhaka|Bangladesh|23.7104|90.4074
        Dili|Timor Leste|-8.5586|125.5736
        Djibouti|Djibouti|11.5890|43.1450
        Dodoma|Tanzania|-6.1722|35.7395
        Doha|Qatar|25.2855|51.5310
        Douglas|Isle of Man|54.1500|-4.4833
        Dublin|Ireland|53.3331|-6.2489
        Dushanbe|Tajikistan|38.5358|68.7790
        Flying Fish Cove|Christmas Island|-10.4217|105.6791
        Fort-de-France|Martinique|14.6037|-61.0742
        Freetown|Sierra Leone|8.4871|-13.2356
        Funafuti|Tuvalu|-8.5243|179.1942
        Gaborone|Botswana|-24.6545|25.9086
        George Town|Cayman Islands|19.2866|-81.3744
        Georgetown|Guyana|6.8045|-58.1553
        Gibraltar|Gibraltar|36.1447|-5.3526
        Gitega|Burundi|-3.4271|29.9246
        Grytviken|South Georgia and the South Sandwich Islands|-54.2811|-36.5092
        Guatemala City|Guatemala|14.6407|-90.5133
        Gustavia|Saint Barthelemy|17.8950|-62.8510
        Hagåtña|Guam|13.4757|144.7489
        Hamilton|Bermuda|32.2949|-64.7830
        Hanoi|Vietnam|21.0245|105.8412
        Harare|Zimbabwe|-17.8277|31.0534
        Havana|Cuba|23.1330|-82.3830
        Hong Kong|Hong Kong|22.2783|114.1747
        Honiara|Solomon Islands|-9.4333|159.9500
        Islamabad|Pakistan|33.7215|73.0433
        Jakarta|Indonesia|-6.2146|106.8451
        Jamestown|Saint Helena|-15.9249|-5.7182
        Jerusalem||31.7690|35.2163
        Juba|South Sudan|4.8517|31.5825
        Kabul|Afghanistan|34.5281|69.1723
        Kampala|Uganda|0.3163|32.5822
        Kathmandu|Nepal|27.7017|85.3206
        Khartoum|Sudan|15.5518|32.5324
        Kigali|Rwanda|-1.9500|30.0588
        Kingston|Jamaica|17.9970|-76.7936
        Kingston (Norfolk Island)|Norfolk Island|-29.0546|167.9663
        Kingstown|Saint Vincent and the Grenadines|13.1553|-61.2274
        Kinshasa|Democratic Republic of the Congo|-4.3276|15.3136
        Kralendijk|Bonaire, Saint Eustatius and Saba|12.1500|-68.2667
        Kuala Lumpur|Malaysia|3.1412|101.6865
        Kuwait City|Kuwait|29.3670|47.9743
        Kyiv|Ukraine|50.4547|30.5238
        Laayoune||27.1418|-13.1880
        Libreville|Gabon|0.3924|9.4536
        Lilongwe|Malawi|-13.9669|33.7873
        Lima|Peru|-12.0432|-77.0282
        Lisbon|Portugal|38.7251|-9.1498
        Ljubljana|Slovenia|46.0511|14.5051
        Lomé|Togo|6.1287|1.2215
        London|United Kingdom|51.5085|-0.1257
        Longyearbyen|Svalbard and Jan Mayen|78.2233|15.6469
        Luanda|Angola|-8.8368|13.2343
        Lusaka|Zambia|-15.4067|28.2871
        Luxembourg|Luxembourg|49.6098|6.1327
        Macau|Macao|22.2006|113.5461
        Madrid|Spain|40.4165|-3.7026
        Majuro|Marshall Islands|7.0897|171.3803
        Male|Maldives|4.1752|73.5092
        Mamoudzou|Mayotte|-12.7823|45.2288
        Managua|Nicaragua|12.1328|-86.2504
        Manama|Bahrain|26.2279|50.5857
        Manila|Philippines|14.6042|120.9822
        Maputo|Mozambique|-25.9655|32.5832
        Mariehamn|Aland Islands|60.0973|19.9348
        Marigot|Saint Martin|18.0682|-63.0830
        Maseru|Lesotho|-29.3167|27.4833
        Mata-Utu|Wallis and Futuna|-13.2816|-176.1745
        Mbabane|Eswatini|-26.3167|31.1333
        Mexico City|Mexico|19.4285|-99.1277
        Minsk|Belarus|53.9002|27.5665
        Mogadishu|Somalia|2.0371|45.3438
        Monaco|Monaco|43.7372|7.4215
        Monrovia|Liberia|6.3005|-10.7969
        Montevideo|Uruguay|-34.9033|-56.1882
        Moroni|Comoros|-11.7022|43.2551
        Moscow|Russia|55.7520|37.6178
        Muscat|Oman|23.5841|58.4078
        N'Djamena|Chad|12.1067|15.0444
        Nairobi|Kenya|-1.2833|36.8167
        Nassau|Bahamas|25.0582|-77.3431
        Nay Pyi Taw|Myanmar|19.7450|96.1297
        New Delhi|India|28.6214|77.2148
        Ngerulmud|Palau|7.5008|134.6238
        Niamey|Niger|13.5137|2.1098
        Nicosia|Cyprus|35.1728|33.3540
        Nouakchott|Mauritania|18.0858|-15.9785
        Nouméa|New Caledonia|-22.2741|166.4488
        Nuku'alofa|Tonga|-21.1368|-175.2011
        Nuuk|Greenland|64.1835|-51.7216
        Oranjestad|Aruba|12.5240|-70.0270
        Ottawa|Canada|45.4112|-75.6981
        Ouagadougou|Burkina Faso|12.3657|-1.5339
        Pago Pago|American Samoa|-14.2781|-170.7025
        Palikir|Micronesia|6.9248|158.1611
        Panama City|Panama|8.9936|-79.5197
        Papeete|French Polynesia|-17.5347|-149.5684
        Paramaribo|Suriname|5.8664|-55.1668
        Paris|France|48.8534|2.3488
        Philipsburg|Sint Maarten|18.0260|-63.0458
        Phnom Penh|Cambodia|11.5625|104.9160
        Plymouth|Montserrat|16.7055|-62.2129
        Podgorica|Montenegro|42.4412|19.2631
        Port Louis|Mauritius|-20.1619|57.4989
        Port Moresby|Papua New Guinea|-9.4772|147.1509
        Port of Spain|Trinidad and Tobago|10.6667|-61.5189
        Port-au-Prince|Haiti|18.5435|-72.3388
        Port-aux-Français|French Southern Territories|-49.3492|70.2194
        Port-Vila|Vanuatu|-17.7365|168.3137
        Porto-Novo|Benin|6.4965|2.6036
        Prague|Czechia|50.0880|14.4208
        Praia|Cabo Verde|14.9315|-23.5125
        Pretoria|South Africa|-25.7449|28.1878
        Pristina|Kosovo|42.6727|21.1669
        Pyongyang|North Korea|39.0339|125.7543
        Quito|Ecuador|-0.2298|-78.5250
        Rabat|Morocco|34.0132|-6.8326
        Ramallah||31.8996|35.2042
        Reykjavík|Iceland|64.1355|-21.8954
        Riga|Latvia|56.9460|24.1059
        Riyadh|Saudi Arabia|24.6877|46.7219
        Road Town|British Virgin Islands|18.4269|-64.6208
        Rome|Italy|41.8919|12.5113
        Roseau|Dominica|15.3017|-61.3881
        Saint George's|Grenada|12.0529|-61.7523
        Saint Helier|Jersey|49.1880|-2.1049
        Saint John's|Antigua and Barbuda|17.1210|-61.8433
        Saint Peter Port|Guernsey|49.4598|-2.5353
        Saint-Denis|Reunion|-20.8823|55.4504
        Saint-Pierre|Saint Pierre and Miquelon|46.7791|-56.1773
        Saipan|Northern Mariana Islands|15.2123|145.7545
        San José|Costa Rica|9.9339|-84.0849
        San Juan|Puerto Rico|18.4663|-66.1057
        San Marino|San Marino|43.9367|12.4464
        San Salvador|El Salvador|13.6893|-89.1872
        Sanaa|Yemen|15.3545|44.2065
        Santiago|Chile|-33.4569|-70.6483
        Santo Domingo|Dominican Republic|18.4719|-69.8923
        São Tomé|Sao Tome and Principe|0.3376|6.7299
        Sarajevo|Bosnia and Herzegovina|43.8486|18.3564
        Seoul|South Korea|37.5660|126.9784
        Singapore|Singapore|1.2897|103.8501
        Skopje|North Macedonia|41.9965|21.4314
        Sofia|Bulgaria|42.6975|23.3241
        Stanley|Falkland Islands|-51.6938|-57.8570
        Sucre|Bolivia|-19.0333|-65.2627
        Suva|Fiji|-18.1368|178.4253
        Taipei|Taiwan|25.0531|121.5264
        Tarawa|Kiribati|1.3278|172.9770
        Tashkent|Uzbekistan|41.2647|69.2163
        Tbilisi|Georgia|41.6914|44.8341
        Tegucigalpa|Honduras|14.0818|-87.2068
        Tehran|Iran|35.6944|51.4215
        The Valley|Anguilla|18.2170|-63.0578
        Thimphu|Bhutan|27.4661|89.6419
        Tirana|Albania|41.3274|19.8187
        Tokyo|Japan|35.6895|139.6917
        Tórshavn|Faroe Islands|62.0097|-6.7716
        Tripoli|Libya|32.8874|13.1873
        Tunis|Tunisia|36.8190|10.1658
        Ulan Bator|Mongolia|47.9077|106.8832
        Vaduz|Liechtenstein|47.1415|9.5215
        Valletta|Malta|35.8997|14.5148
        Vatican City|Vatican|41.9027|12.4541
        Victoria|Seychelles|-4.6200|55.4550
        Vienna|Austria|48.2085|16.3721
        Vientiane|Laos|17.9667|102.6000
        Vilnius|Lithuania|54.6892|25.2798
        Warsaw|Poland|52.2298|21.0118
        Washington|United States|38.8951|-77.0364
        Wellington|New Zealand|-41.2866|174.7756
        West Island|Cocos Islands|-12.1568|96.8225
        Willemstad|Curacao|12.1225|-68.8864
        Windhoek|Namibia|-22.5594|17.0832
        Yamoussoukro|Ivory Coast|6.8205|-5.2767
        Yaoundé|Cameroon|3.8667|11.5167
        Yaren|Nauru|-0.5508|166.9252
        Yerevan|Armenia|40.1776|44.5126
        Zagreb|Croatia|45.8144|15.9780
    """
}
