## Food ordering alkalmazás

Ez az alkalmazás egy ételrendelő rendszer háttérszolgáltatása. A vásárlók regisztrálnak, böngészik az éttermeket, és rendelést adnak le a menüjükről. Az éttermek karbantartják a saját menüjüket, és léptetik a hozzájuk beérkezett rendelések állapotát. A szolgáltatás Java 21 alatt fut, Spring Boot 4 keretrendszerrel, és Hibernate segítségével kezeli a perzisztenciát.

## Build és futtatás

Az alkalmazás Java 21 alatt fordul, és a mellékelt Maven wrappert használja, tehát külön Maven telepítésre nincs szükség. A teljes build a tesztekkel együtt a `./mvnw clean verify` paranccsal fut le.

Indításhoz a `dev` profilt érdemes bekapcsolni. Bash vagy zsh alatt így indul.

```
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

PowerShell alatt ugyanez idézőjel nélkül nem működik, mert a shell kettévágja az argumentumot, és a Maven a `.run.profiles=dev` részt önálló lifecycle phase névnek hiszi. Ott ez a helyes alak.

```
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Shelltől függetlenül a profil környezeti változóból is megadható, `SPRING_PROFILES_ACTIVE` néven, `dev` értékkel. Ilyenkor a `./mvnw spring-boot:run` önmagában elég.

A `dev` profil bekapcsol egy seedert, amely két éttermet, négy menüelemet és két felhasználót vesz fel, így az API azonnal kipróbálható anélkül, hogy kézzel kellene sorokat felvinni. A két felhasználó az `owner@example.com` és a `jane@example.com`, mindkettő jelszava `supersecret`. A profil nélküli indítás ugyanígy működik, csak üres adatbázissal.

Az alkalmazás a 8080-as porton hallgat. A Swagger felület a `/swagger-ui.html` címen érhető el, a H2 konzol pedig a `/h2-console` címen. Az adatbázis a memóriában él, tehát minden újraindítás üres állapotból kezd.

A Swagger felületen a `POST /auth/login` és a `POST /auth/register` token nélkül hívható, a többi végpont viszont Bearer tokent vár. A bejelentkezés után kapott tokent az Authorize gombra kattintva lehet megadni, onnantól a felület minden kérésbe beteszi az `Authorization` headert.

## A domain réteg

Az entitások a `hu.mindtechapps.foodorder.domain` csomagban helyezkednek el. Hat táblát képeznek le, és a köztük lévő kapcsolatok mindegyike lazy betöltésű, mert egyetlen olyan lekérdezés sincs, ahol minden kapcsolt adatra egyszerre szükség lenne. Ahol mégis együtt kell hozniuk az adatokat, ott a repository rétegben egy entity graph gondoskodik róla, hogy ne fusson külön lekérdezés minden sorra.

### Felhasználók és szerepkörök

A rendszerben egyetlen felhasználói entitás van, a `User`, amelyet a `users` tábla tárol. Az e-mail cím egyedi, ez azonosítja a felhasználót a bejelentkezéskor, a jelszó pedig BCrypt hashként kerül az adatbázisba. A szerepkört egy `Role` enum írja le, amelynek két értéke van, a `CUSTOMER` és a `RESTAURANT_OWNER`.

Azért esett a választás egyetlen közös entitásra a külön vásárló és étterem táblák helyett, mert mindkét szereplő ugyanazon a bejelentkezési végponton lép be. Két külön entitás esetén a bejelentkezésnek előbb ki kellene találnia, melyik táblában keresse a felhasználót, és a felhasználó lekérdezésére adott válasz sem lenne egységes. A feladat mérete pedig nem indokolja a szerepkörök külön táblába szervezését, hiszen egy felhasználó egyszerre csak az egyik szerepet tölti be.

### Éttermek és menüelemek

A `Restaurant` egy étterem alapadatait tartja nyilván, és hivatkozik a tulajdonosára, aki egy `RESTAURANT_OWNER` szerepkörű felhasználó. Ez a hivatkozás dönti el, hogy ki szerkesztheti az étterem menüjét, és ki léptetheti a rendeléseit. Az éttermeknek van egy `active` flagjük is. Egy megszűnt étterem nem törlődik az adatbázisból, csak inaktívvá válik, mert a korábbi rendelések továbbra is hivatkoznak rá, és a rendelési előzményeknek meg kell maradniuk.

A `MenuItem` egy ételt ír le, amely mindig pontosan egy étteremhez tartozik. Az ár `BigDecimal` típusú, tíz számjegy pontossággal és két tizedesjeggyel, így nem léphet fel a lebegőpontos ábrázolásból fakadó kerekítési hiba. A menüelemnek szintén van egy `available` flagje, amellyel egy átmenetileg elfogyott étel kivehető a rendelhető tételek közül anélkül, hogy eltűnne a menüről.

### Rendelések

A rendelést az `Order` entitás írja le, amelyet az `orders` tábla tárol. A tábla neve azért nem `order`, mert az foglalt szó az SQL nyelvben. Egy rendelés hivatkozik a leadó vásárlóra és arra az étteremre, ahová leadták, ismeri a saját állapotát, és tárolja a végösszeget.

A rendelés tételeit az `OrderItem` entitás tartja nyilván. Minden tétel hivatkozik arra a menüelemre, amelyet megrendeltek, és tárolja a darabszámot, valamint az esetleges külön kérést. A tétel azonban ezen felül lementi a rendelés pillanatában érvényes egységárat is egy külön oszlopba. Erre azért van szükség, mert ha csak a menüelemre mutató hivatkozás létezne, akkor egy későbbi áremelés visszamenőleg átírná a régi rendelések végösszegét, és a korábban kiállított számlák már nem egyeznének a rendszerben látható adatokkal. Ugyanezt a gondolatot követi a rendelés `totalAmount` mezője is, amely a tételek line totaljából számolódik, és a rendelés leadásakor befagy.

A rendelés állapota négy értéket vehet fel, amelyek egymás után következnek. A beérkezett rendelés előbb készül, majd elkészül, végül kiszállítják. Az `OrderStatus` enum maga tudja, hogy egy adott állapotból mely állapotokba lehet továbblépni, és a haladás mindig egyirányú. Egy kiszállított rendelés nem kerülhet vissza beérkezett állapotba. Ezt a szabályt az `Order` entitás kényszeríti ki, amely szándékosan nem tesz elérhetővé nyilvános settert az állapotra. Az állapot kizárólag egy erre szolgáló metóduson keresztül mozdulhat el, amely előbb ellenőrzi az átmenet érvényességét, és csak utána ír.

Ugyanez a metódus vezeti a history bejegyzéseket is. Minden állapotváltásról egy új sor keletkezik az `OrderStatusHistory` táblában, amely rögzíti az új állapotot, a váltás időpontját, és azt a felhasználót, aki elvégezte. Ez a tábla append only, sosem módosul, csak bővül. Így a rendelés teljes életútja visszakereshető marad, és ez adja majd az alapját a vásárló felé küldött valós idejű státuszértesítéseknek.

A rendelés tartalmaz egy verziószámot is, amely optimistic locking megoldást valósít meg. Ha két étteremdolgozó egyszerre próbálja léptetni ugyanazt a rendelést, akkor a később mentő fél hibát kap, ahelyett hogy némán felülírná a másik módosítását.

### Közös mapped superclassok

Minden entitás egy közös mapped superclassból származik, amely az azonosítót tartalmazza, és megvalósítja az `equals` és a `hashCode` metódust. Ez a megvalósítás két okból nem triviális. Egyrészt kibontja a Hibernate proxykat, különben egy lazy módon betöltött entitás sosem lenne egyenlő ugyanazon entitás közvetlenül betöltött példányával. Másrészt a hash értéket az osztályból származtatja, nem az azonosítóból, mert az azonosító csak a flush pillanatában kapja meg az értékét, és egy változó hash miatt az entitás elveszne egy `HashSet`-ben, amelybe mentés előtt tettük.

Ezért nem használok Lombok `@Data` annotációt sem az entitásokon. Az általa generált `toString` bejárná a lazy kapcsolatokat, és minden logolás felesleges lekérdezéseket indítana el.

Azok az entitások, amelyeknél érdekes, hogy mikor jöttek létre és mikor módosultak utoljára, egy további mapped superclassból származnak. A `createdAt` és az `updatedAt` mezőt a Spring Data auditing tölti ki automatikusan, amelyet a `JpaConfig` osztály kapcsol be.

## Adatbázis

Egy memóriában futó H2 adatbázis szolgál ki minden kérést, és a sémát a Hibernate `ddl-auto` beállítása építi fel az entitásokból induláskor. Az adatbázis minden leállításkor eltűnik, így a demó mindig tiszta állapotból indul.

A Liquibase changelog ettől függetlenül elkészült, és a `db/changelog` könyvtárban található. Ez írja le a beadáshoz kért, táblákat létrehozó sémát. A `spring.liquibase.enabled` értéke viszont szándékosan `false`, tehát az alkalmazást továbbra is a Hibernate inicializálja.

A feladat a tábla-létrehozó SQL scriptet is kéri. Ez a `docs/schema-h2.sql` fájlban található, és a changelogból generáltam a `liquibase updateSQL` paranccsal, H2 dialektusra. Csak dokumentáció, az alkalmazás nem futtatja.

A changelog XML changesetekben van megírva, nem nyers SQL-ben. Így nem kötődik egyetlen adatbázis dialektusához sem, mert a `createTable` és az `addForeignKeyConstraint` elemekből a Liquibase maga generálja a célrendszernek megfelelő DDL-t. Egy nyers SQL changelog ezzel szemben szó szerint elmenne az adatbázisnak, és a Hibernate által generált alak például MySQL alatt elhasalna, mert az `identity` oszlopot és az oszlopnév nélküli idegen kulcsot másképp írja le.

Ennek egyszerű oka van. Egy memóriában élő adatbázisnál, amely minden indításkor újraépül, a migrációnak nincs mit migrálnia, és a changelog csak egy második helyet jelentene, ahol a sémát karban kell tartani. A Liquibase akkor válik értelmessé, amikor megjelenik egy tartósan élő adatbázis, például egy közös teszt vagy staging környezet, ahol a séma verziózott lépésekben fejlődik, és a meglévő adatokat nem lehet eldobni. Ehhez a demóhoz erre nincs szükség, a működést a Hibernate által épített séma tökéletesen szemlélteti.

A changelogot futtatva ellenőriztem. Ideiglenesen bekapcsolt Liquibase mellett, `ddl-auto` `validate` üzemmódban indítottam el az alkalmazást, tehát a Hibernate a Liquibase által épített sémát vetette össze az entitásokkal. Az alkalmazás elindult, és a teljes rendelési folyamat lefutott rajta.

Két részletre figyelni kellett. Az `@Enumerated(STRING)` mezőket a Hibernate alapból a H2 natív `enum` típusára képezi, amely más adatbázison nem hordozható. A `hibernate.type.preferred_enum_jdbc_type` property erre nincs hatással, ha a mezőn explicit `@Enumerated` szerepel, ezért a három enum mező `@JdbcTypeCode(SqlTypes.VARCHAR)` annotációt kapott. Így a `ddl-auto` és a changelog ugyanazt a `varchar` oszlopot használja.

A másik, hogy a `check` constraintnek nincs hordozható changeType-ja a Liquibase-ben, ezért az enum értékeket felsoroló ellenőrzés nem került bele a changelogba. Az oszlop `varchar(32)`, az érvényes értékeket pedig a Java enum garantálja. Egy tartós adatbázisnál, ahol más rendszerek is írhatnak a táblába, ezt egy adatbázisspecifikus `sql` changeSetben pótolni kellene.

## Biztonság

A szolgáltatás stateless authentikációt használ. A bejelentkezéskor a felhasználó egy aláírt JWT tokent kap, amelyet minden további kérésnél az `Authorization` headerben küld vissza. A tokent egy filter ellenőrzi, amely a benne található e-mail cím alapján betölti a felhasználót, és beállítja a `SecurityContext`-et. Érvénytelen vagy lejárt token esetén a filter nem dob hibát, hanem authentikáció nélkül engedi tovább a kérést, és a védett végpontokon a Spring Security adja vissza a megfelelő hibakódot. Így a nyilvános végpontok akkor is elérhetők maradnak, ha a kliens véletlenül egy elavult tokent visz magával.

Idő hiányában a megoldás egyetlen, viszonylag hosszú élettartamú tokennel dolgozik. Éles rendszerben ezt érdemes lenne kettébontani egy rövid élettartamú access tokenre és egy hosszabb élettartamú refresh tokenre. Az access token néhány perc után lejárna, így egy kiszivárgott token csak rövid ideig lenne használható, a refresh token pedig lehetővé tenné, hogy a felhasználónak ne kelljen újra bejelentkeznie. A refresh tokeneket ilyenkor tárolni kell, hogy visszavonhatók legyenek, például kijelentkezéskor vagy jelszóváltáskor.

A jelszavak BCrypt algoritmussal hashelve kerülnek az adatbázisba. A token aláírásához használt secret környezeti változóból felülírható, és éles környezetben felül is kell írni, mert az `application.yaml` fájlban szereplő érték csak fejlesztéshez való.

Érdemes megjegyezni, hogy a regisztrációs végpont jelenleg elfogadja a kért szerepkört, tehát bárki létrehozhat magának étteremtulajdonosi hozzáférést. Egy valódi rendszerben az étteremtulajdonosi fiókokat külön folyamatban, jóváhagyás mellett kellene létrehozni.

A filter minden védett kérésnél lekérdezi a felhasználót az adatbázisból, ahelyett hogy a token claimjeiből építené fel a principalt. Ez kérésenként egy lekérdezésbe kerül, cserébe egy letiltott felhasználó azonnal kiesik, és nem kell megvárni, amíg a tokenje lejár. Ekkora terhelésnél a csere megéri. Ha a kérések száma megnőne, egy rövid élettartamú cache venné le a terhet az adatbázisról.

## Végpontok

A hitelesítéshez három végpont tartozik. A `POST /auth/register` létrehoz egy felhasználót, a `POST /auth/login` tokent ad cserébe a credentialsért, a `GET /auth/who-am-i` pedig visszaadja a bejelentkezett felhasználót. Az első kettő nyilvános, a többi végpont mind tokent vár.

Az éttermek oldalán a `GET /restaurants` felsorolja az aktív éttermeket, a `GET /restaurants/{id}` egyetlen éttermet ad vissza a menüjével együtt, a `GET /restaurants/{id}/menu` pedig csak a menüt.

A rendeléseknél a `POST /orders` ad le egy rendelést. A kérés törzse a feladatkiírásnak megfelelően tartalmazhat egy `customerId` mezőt, a szolgáltatás azonban nem hisz neki. A vásárló kilétét mindig a tokenből veszi, és ha a törzsben más azonosító szerepel, a kérés elutasításra kerül. Enélkül bárki rendelhetne más nevében.

A `GET /orders` jelentése a hívó szerepkörétől függ. Vásárlóként a saját rendeléseit adja vissza, étteremtulajdonosként pedig azoknak a rendeléseknek a listáját, amelyek a tulajdonos éttermeihez érkeztek. A `GET /orders/{id}` egyetlen rendelést ad vissza a vásárló adataival és a tételekkel, de csak annak, aki jogosult rá látni. A `PATCH /orders/{id}` lépteti a rendelés állapotát, és kizárólag annak az étteremnek a tulajdonosa hívhatja, ahová a rendelés érkezett.

Az állapot értékei a feladatkiírás szerinti `received`, `preparing`, `ready` és `delivered` alakban is elfogadottak, mert a Jackson kis és nagybetűre érzéketlenül olvassa be az enumot. A válaszban az érték nagybetűvel jelenik meg.

## Tesztek

A tesztek szándékosan nem törekednek teljes lefedettségre. Két helyre kerültek, oda, ahol a hibának valódi következménye lenne.

Az `OrderStatusTest` az állapotgépet rögzíti. Ellenőrzi a három érvényes lépést, azt hogy visszafelé nem lehet menni, hogy egy lépés nem ugorható át, és hogy egyetlen állapot sem léphet önmagába. Ez tiszta unit teszt, nem indít Spring contextet.

Az `OrderServiceTest` a service logikáját fedi mockolt repositorykkal. Igazolja a végösszeg számítását, és külön teszt bizonyítja, hogy egy utólagos áremelés nem írja át egy már leadott rendelés tételárát. Lefedi a hamisított `customerId` esetét, az idegen étterem menüelemét, a nem elérhető ételt, az érvénytelen állapotátmenetet, és azt is, hogy egy étteremtulajdonos nem nyúlhat egy másik étterem rendeléséhez.

Ez utóbbi ágat élő kérésekkel nem tudtam kipróbálni, mert a seeder csak egy étteremtulajdonost hoz létre. Hogy a teszt valóban véd, azt úgy ellenőriztem, hogy a tulajdonosi vizsgálatot ideiglenesen mindig igazra állítottam. A teszt elbukott, majd a kód visszaállítása után újra zöld lett.

## Amit nem csináltam meg

A menü szerkesztése kimaradt. A feladat bevezetője megemlíti, hogy az éttermek karbantartják a menüjüket, a megvalósítandó végpontok listája viszont csak olvasásra kéri a menüt, létrehozásra, módosításra és törlésre nem. A listát tekintettem mérvadónak. Egy étteremtulajdonos jelenleg a rendelések állapotát tudja léptetni, a menüelemeket nem szerkesztheti. A kiegészítés nem járna új gondolattal, mert a tulajdonjog ellenőrzése ugyanaz lenne, mint a rendelések esetében.

A valós idejű státuszértesítés bónusz feladat volt, és időhiány miatt kimaradt. Az alapja viszont már készen áll, mert minden állapotváltás sort ír a history táblába. A megoldás egy Server Sent Events végpont lenne, amelyre a vásárló feliratkozik a rendelése azonosítójával, és az állapotváltáskor publikált application event alapján kapna értesítést.

A Liquibase changelog elkészült, de nem az inicializálja az alkalmazást, hanem továbbra is a Hibernate. Ennek indoklása az adatbázisról szóló szakaszban olvasható.

A tesztek között nincs integrációs teszt, amely a teljes filter chaint és a JWT feldolgozását is átfutná. A végpontokat kézzel, futó alkalmazáson teszteltem végig, de ezt a lefedettséget egy `@SpringBootTest` és `MockMvc` páros adná meg automatikusan.
