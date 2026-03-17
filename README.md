# Étude de cas – Coopain

## Mission 1 – Gestion des demandes d'insémination

### 1.1
En analysant la requête, on constate que la sous-requête utilise `MIN(date)`, ce qui indique que Coopain choisit systématiquement le lot de paillettes dont la date de collecte est la plus ancienne, pour un taureau et un type de paillette donnés, à condition qu'il reste encore au moins une paillette disponible dans ce lot (`stockRestant >= 1`).

### 1.2
La date de collecte provient de l'attribut `date` de la table `Lot`. Elle nécessite une transformation pour être convertie au format spécifique "AAJJJ".
*   **N° d'agrément du CCS** : Ne provient pas de la base de données ; c'est une constante (le numéro de Coopain) inscrite en dur dans le système, sans transformation nécessaire.
*   **N° national d'identification du taureau** : Correspond à l'attribut `idNational` de la table `Taureau`. Aucune transformation n'est requise.
*   **Code à barres** : Nécessite l'extraction de trois données : l'attribut `numeroIE` de la table `Taureau`, ainsi que les attributs `date` et `numero` de la table `Lot`. Ces éléments subissent une transformation puisqu'ils doivent être concaténés et encodés au format "128 CRT".
*   **N° IE du taureau** : Provient directement de l'attribut `numeroIE` de la table `Taureau`, sans aucune transformation.
*   **Quantième de la date de collecte** : Utilise l'attribut `date` de la table `Lot`. Il nécessite une transformation consistant à calculer le nombre de jours écoulés entre le 01/01/2002 et cette date.
*   **Numéro de lot de prélèvement** : C'est l'attribut `numero` de la table `Lot`, affiché tel quel sans transformation.
*   **Code de la race** : Récupéré via l'attribut `codeRace` de la table `Taureau` (ou code de la table Race), sans transformation.
*   **Nom du taureau** : Provient de l'attribut `nom` de la table `Taureau`. La donnée ne subit pas de transformation, elle est simplement mise en gras lors de l'impression.

### 1.3
```sql
SELECT TypePaillette.libelle, Tarif.prixPaillette 
FROM Tarif 
JOIN TypePaillette ON Tarif.idTypePaillette = TypePaillette.id 
WHERE Tarif.idNationalTaureau = 'FR0103015562';
```

### 1.4
```sql
SELECT t.idNational, t.nom, SUM(Lot.stockRestant) AS stock_total
FROM Taureau t
JOIN Lot ON t.idNational = Lot.idNationalTaureau
GROUP BY t.idNational, t.nom
ORDER BY stock_total ASC;
```

### 1.5
Les tables existantes conservées du schéma actuel sont les suivantes : `Taureau`, `TypePaillette` et `Lot`.

Les nouvelles tables à ajouter sont :
*   **Secteur** : contient `idSecteur`, `nom` et `description`. Elle représente la zone géographique d'affectation des inséminateurs et des adhérents.
*   **Vehicule** : contient `immatriculation` (clé primaire), `marque`, `modele` et `dateAchat`. Elle représente les véhicules équipés de cuves à azote.
*   **Adherent** : contient `idAdherent`, `adresse` et `#idSecteur`. Chaque adhérent est rattaché à un secteur géographique.
*   **Vache** : contient `idNationalVache`, `nom` et `#idAdherent`. Chaque vache appartient à un adhérent.
*   **Inseminateur** : contient `numeroLicence` (clé primaire), `#idSecteur` et `#immatriculationVehicule`. L'inséminateur est affecté à un secteur et doté d'un véhicule.
*   **Demande** : contient `numeroDemande`, `dateDemande`, `dateInsemination`, `heureInsemination`, `temperatureAmbiante`, `compteRendu`, ainsi que les clés étrangères `#idAdherent`, `#idNationalVache`, `#idNationalTaureauChoisi`, `#idTypePaillette`, `#numeroLicenceInseminateur`, et la clé composite (`#idNationalTaureauLot`, `#dateLot`, `#numeroLot`) référençant la table `Lot`. Les champs d'insémination sont renseignés après l'acte par l'inséminateur.

---

## Mission 2 – Nouvelles fonctionnalités MobiSemin

### 2.1
Le scénario d'erreur manquant est le suivant : si le kilométrage de fin saisi par l'inséminateur est inférieur ou égal au kilométrage de début, le système affiche un message d'erreur et renvoie l'utilisateur à l'étape 3 pour qu'il corrige sa saisie.

### 2.2
```java
strReq = "CREATE TABLE histoKm(" +
         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
         "dateTournee TEXT, " +
         "kmDebut INTEGER, " +
         "kmFin INTEGER, " +
         "idVehicule INTEGER, " +
         "idInseminateur INTEGER)";
db.execSQL(strReq);
```

### 2.3
En cas de vol ou de perte d'un ordiphone, deux critères DICP sont compromis. La confidentialité est menacée car une personne mal intentionnée peut accéder aux données personnelles des éleveurs stockées en clair dans la base SQLite locale. L'intégrité est également en danger puisque ces données peuvent être falsifiées avant d'être synchronisées avec le serveur central. Pour y remédier, il faut chiffrer la base locale avec un outil comme SQLCipher, et déployer une solution MDM permettant d'effacer les données à distance en cas de perte.

### 2.4
Stocker ou transmettre un mot de passe en clair est une faille critique : toute personne ayant accès à la base ou interceptant le trafic réseau peut immédiatement le lire et usurper l'identité de l'inséminateur. La solution est de hacher les mots de passe avant stockage (par exemple avec BCrypt), d'imposer HTTPS pour chiffrer les échanges réseau, et d'utiliser des jetons d'authentification plutôt que de faire transiter le mot de passe à chaque requête.

---

## Mission 3 – Gestion des tournées

### 3.1.1
Ce mécanisme s'appelle la surcharge de méthode (overloading). Il permet à une même classe de posséder plusieurs méthodes avec le même nom, à condition que leurs signatures diffèrent, c'est-à-dire que le nombre ou le type de leurs paramètres soit différent. Ici, `CATournee()` sans paramètre retourne le CA total, tandis que `CATournee(TypePrestation)` le filtre par type de prestation.

### 3.1.2
```java
public String getCoordGPS() {
    return this.latitude + " " + this.longitude;
}
```

### 3.1.3
```java
public ArrayList<Adherent> getAdherents() {
    ArrayList<Adherent> lesAdherents = new ArrayList<Adherent>();
    for (Visite uneVisite : this.laTournee.getLesVisites()) {
        lesAdherents.add(uneVisite.getLeAdherent());
    }
    return lesAdherents;
}
```

### 3.1.4
```java
public float montantAFacturer() {
    float montantTotal = 0.0f;
    for (PrestationVisite prestation : this.lesPrestationsVisite) {
        montantTotal += prestation.getNombreActes() * prestation.getLeTypePrestation().getPrixForfaitaire();
    }
    return montantTotal;
}
```

### 3.2
```java
@Before
public void setUp() throws Exception {
    tp1 = new TypePrestation("Insémination", 100);
    tp2 = new TypePrestation("Echographie", 10);
    ins1 = new Inseminateur("Petit", "Ferdinand", "0600000100");
    adh1 = new Adherent("Duboeuf", "Georges", "0600000020", "48.5331", "7.72");
    adh2 = new Adherent("Cow", "Marguerite", "0600000003", "48.5833", "7.75");

    t1 = new Tournee(new SimpleDateFormat("dd-MM-yyyy").parse("06-05-2020"), ins1);
    gt = new GestionTournee(t1);
    v1 = new Visite(adh1, "09:00");
    v1.ajouterPrestationVisite(tp1, 3);
    v1.ajouterPrestationVisite(tp2, 1);
    v2 = new Visite(adh2, "10:30");
    v2.ajouterPrestationVisite(tp1, 1);
}

@Test
public void testCATournee() {
    assertEquals(0.0f, gt.CATournee(), 0.001f);
    gt.ajouterVisite(v1);
    assertEquals(310.0f, gt.CATournee(), 0.001f);
    gt.ajouterVisite(v2);
    assertEquals(410.0f, gt.CATournee(), 0.001f);
}
```

### 3.3
Une attaque Man-in-the-Middle consiste pour un attaquant à s'intercaler entre l'application mobile et le serveur lors de la synchronisation, par exemple en se positionnant sur le même réseau Wi-Fi public. Il peut alors lire ou modifier les données échangées sans que ni l'application ni le serveur ne s'en aperçoivent. Pour contrer cela, il est indispensable d'imposer le protocole HTTPS, qui repose sur TLS pour chiffrer l'intégralité des échanges et garantir leur intégrité de bout en bout.

---

## Comprendre l'architecture et les choix techniques

1. **Traçabilité des paillettes** : Pour assurer un suivi sanitaire rigoureux, chaque paillette doit pouvoir être retracée jusqu'à son taureau d'origine (via son numéro national et sa race), son lot de collecte (date de congélation) et le centre de production qui l'a conditionnée.
2. **Choix de SQLite pour MobiSemin** : SQLite est une base de données embarquée ne nécessitant aucun serveur, ce qui la rend particulièrement adaptée au stockage local sur mobile. Elle permet à l'application de fonctionner sans connexion réseau, ce qui est essentiel dans les zones rurales souvent mal couvertes.
3. **Risques liés à la perte du smartphone** : Deux critères sont impactés. Sur le plan de la confidentialité, les données personnelles des éleveurs accessibles en clair constituent une violation potentielle du RGPD. Sur le plan de l'intégrité, un individu malveillant pourrait falsifier les données locales avant leur synchronisation avec le serveur central.
4. **Stockage des mots de passe** : Conserver des mots de passe en clair expose l'ensemble des comptes utilisateurs en cas de fuite de données. Il est indispensable d'appliquer un hachage cryptographique comme BCrypt, combiné à un sel aléatoire, afin de rendre toute tentative de déchiffrement inopérante.
5. **Attaque Man-in-the-Middle** : Ce type d'attaque consiste à s'intercaler discrètement entre l'application mobile et le serveur, par exemple via un réseau Wi-Fi public non sécurisé, afin d'intercepter ou d'altérer les données en transit lorsque les échanges ne sont pas chiffrés par HTTPS.
6. **Bénéfices d'un ORM comme Hibernate** : Hibernate assure automatiquement la correspondance entre les objets Java et les tables de la base MySQL, évitant ainsi d'écrire manuellement des requêtes SQL. Cela représente un gain de temps notable, réduit les risques d'injection SQL et facilite un éventuel changement de SGBD.
7. **Calcul du CA par délégation** : La classe `GestionTournee` parcourt l'ensemble des objets `Visite` de la tournée et délègue à chacun le calcul de son propre montant via `montantAFacturer()`. Cette méthode multiplie elle-même le nombre d'actes par le prix forfaitaire du `TypePrestation` associé.
8. **Rôle de `@BeforeEach` dans JUnit 5** : Cette annotation désigne une méthode exécutée automatiquement avant chaque test. Son rôle est de préparer un environnement de test propre et identique à chaque fois, garantissant ainsi que les tests sont totalement indépendants les uns des autres.
9. **Test avec zéro acte** : Ce test couvre un cas limite important : il vérifie que tenter d'ajouter une prestation avec zéro acte ne provoque pas d'erreur et n'affecte pas le chiffre d'affaires calculé, assurant ainsi la robustesse de la logique de facturation.
10. **Communication JavaFX / ApiService** : Le contrôleur JavaFX intercepte les interactions de l'utilisateur avec l'interface et transmet les demandes à `ApiService`. Ce dernier exécute la requête réseau, désérialise la réponse (par exemple au format JSON) en objets Java, puis les retourne au contrôleur qui se charge de mettre à jour l'affichage.
