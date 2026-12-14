# Achat - Stock - Vente

Application Spring Boot de gestion des achats, des stocks et des ventes, dans le
contexte d'une entreprise de vente de farine.

Le parcours métier de bout en bout est décrit dans [README_FLUX.md](README_FLUX.md).

## Module Achat

Le schéma PostgreSQL du module achat est défini par cinq migrations SQL :

```text
migration/V1__init.sql                    # tables et référentiels
migration/V2__controles.sql               # règles métier, index, vues, audit
migration/V3__donnees_demonstration.sql   # comptes, centres et articles de démo
migration/V4__consultation.sql            # consultations, pro-formas, fournisseurs de démo
migration/V5__reception_depots.sql        # dépôts stock / quarantaine et mouvements par lot
```

Il couvre le circuit complet :

```text
Demande d'achat (DA)
  -> approbation N1 / N2 / N3
  -> consultation / pro-forma fournisseur
  -> bon de commande (BC)
  -> réception partielle + contrôle qualité
  -> facture fournisseur
  -> rapprochement 3 pièces (BC / réception / facture)
  -> paiement partiel ou multi-factures
  -> retour fournisseur et avoir
```

### Interface web de la demande d'achat

Le premier module du circuit dispose d'une interface Thymeleaf complète, en
français, adossée aux règles serveur :

- création d'un brouillon par le demandeur (centre de coût, date souhaitée,
  justification, lignes d'articles avec quantité et prix estimé) ;
- calcul automatique des montants HT, TVA et TTC à partir du taux de TVA de
  chaque article ;
- soumission au circuit de validation, puis contrôle de la disponibilité
  budgétaire par la Finance (total HT comparé au budget du centre) ;
- approbation cumulative N1 / N2 / N3 selon les seuils configurables
  d'`approval_rule` ;
- rejet obligatoirement motivé, y compris pour budget insuffisant avant même
  la vérification budgétaire ;
- historique horodaté des étapes et journal d'audit ;
- interdiction pour le créateur d'approuver ou de rejeter sa propre demande ;
- tableau de bord, filtres par statut / centre de coût et recherche.

| Écran | URL | Rôles concernés |
|---|---|---|
| Connexion | `/login` | tous |
| Liste et indicateurs | `/demandes-achat` | tous |
| Nouvelle demande | `/demandes-achat/nouveau` | tout utilisateur authentifié |
| Détail et circuit | `/demandes-achat/{id}` | tous |
| Vérification budgétaire | `POST /demandes-achat/{id}/verifier-budget` | Finance |
| Approbation / rejet | `POST /demandes-achat/{id}/approuver` et `/rejeter` | rôle du niveau courant |

Cycle de vie : `BROUILLON -> SOUMIS -> APPROUVE` ou `REJETE`.
Seul le créateur peut modifier, soumettre ou supprimer un brouillon.

### Interface web du circuit d'approbation

Le circuit est piloté par la table `approval_rule` et dispose d'un tableau de
bord dédié, accessible depuis le menu **Approbations**.

- tableau de bord `/approbations` : demandes en validation, file d'attente
  personnelle, budgets à vérifier, avancement de chaque circuit et seuils
  actifs ;
- configuration `/approbations/regles`, réservée au Directeur : plafonds N1 /
  N2 / N3, rôle attendu par niveau et caractère cumulatif ;
- seuils interprétés en tranches `(minimum, maximum]` : avec les valeurs
  recommandées, N1 couvre jusqu'à 1 M Ar, N2 de plus de 1 M Ar à 5 M Ar et N3
  au-delà de 5 M Ar ; une règle cumulative ajoute les niveaux inférieurs ;
- prévisualisation du circuit requis sur un brouillon, avant sa soumission ;
- approbation avec commentaire ou rejet motivé depuis le détail de la demande ;
- contrôle budgétaire indépendant du rôle approbateur configuré : la file
  Finance propose toujours « Vérifier le budget », même si le niveau 1 est
  confié à un autre rôle ;
- avant le contrôle budgétaire, seule la Finance peut rejeter une demande
  (budget insuffisant) ; les autres rôles doivent attendre la vérification ;
- séparation stricte : le créateur ne voit pas les boutons de décision pour sa
  propre demande, le service refuse l'action et le trigger
  `verifier_separation_approbateur` la bloque également en base.

| Écran | URL | Rôles concernés |
|---|---|---|
| Tableau de bord des approbations | `/approbations` | tous |
| Configuration des seuils | `GET/POST /approbations/regles` | Directeur |
| Décision d'une étape | `POST /demandes-achat/{id}/approuver` et `/rejeter` | rôle du niveau courant, hors créateur |

### Interface web de la consultation / pro-formas

Une fois la demande d'achat approuvée, l'acheteur lance une consultation
fournisseurs, collecte les pro-formas et compare les offres sur le prix, le
délai, la qualité et les conditions.

- création d'une consultation pour une DA `APPROUVE`, avec au moins deux
  fournisseurs sollicités, une date limite de réponse et un critère de décision
  (`PRIX`, `DELAI`, `QUALITE`, `CONDITIONS` ou `GLOBAL`) ;
- suivi des sollicitations (`SOLLICITE`, `REPONDU`, `REFUSE`, `SANS_REPONSE`) ;
- saisie d'une pro-forma par fournisseur : numéro, date, délai annoncé, note
  qualité (0 à 5), conditions et prix unitaires ; les articles et quantités
  sont repris de la DA et les totaux HT / TVA / TTC sont calculés ;
- comparaison classée des offres avec score global (prix 50 %, délai 30 %,
  qualité 20 %), mise en évidence du meilleur prix, du meilleur délai et de la
  meilleure qualité, puis tableau article par article ;
- clôture avec retenue d'une seule offre et motif obligatoire, ou annulation
  motivée de la consultation.

| Écran | URL | Rôles concernés |
|---|---|---|
| Liste et indicateurs | `/consultations` | tous |
| Nouvelle consultation | `/consultations/nouvelle` | Acheteur |
| Détail et comparaison | `/consultations/{id}` | tous |
| Modification | `POST /consultations/{id}` et `GET /consultations/{id}/modifier` | Acheteur |
| Saisie d'une pro-forma | `GET/POST /consultations/{id}/proformas/{fournisseurId}` | Acheteur |
| Clôture | `POST /consultations/{id}/cloturer` | Acheteur |
| Annulation | `POST /consultations/{id}/annuler` | Acheteur |

Cycle de vie : `OUVERTE -> CLOTUREE` ou `ANNULEE`. Une seule consultation peut
être ouverte à la fois pour une même DA ; au moins deux pro-formas reçues sont
nécessaires pour clôturer.

### Interface web de réception et contrôle qualité

Le magasinier prépare une réception à partir d'un BC approuvé ou partiellement
reçu. Il enregistre le BL fournisseur, les quantités reçues et acceptées, le
dépôt de stock, le lot, la péremption et le motif de refus éventuel.

- la quantité refusée est calculée comme `reçue - acceptée` et isolée au dépôt
  de quarantaine ;
- la validation crée les mouvements de stock par article, dépôt et lot ;
- seule la quantité acceptée augmente le reçu accepté du BC ; les quantités
  refusées restent en quarantaine jusqu'à leur retour ou traitement ;
- un BC passe à `PARTIELLEMENT_RECU` ou `CLOTURE` selon les quantités acceptées ;
- les brouillons sont modifiables/supprimables par un Magasinier, tandis qu'une
  réception validée est immuable ;
- un même numéro de BL ne peut être utilisé deux fois pour le même BC.

| Écran | URL | Rôles concernés |
|---|---|---|
| Liste des réceptions | `/receptions` | tous |
| Préparer une réception | `/receptions/nouveau?bonCommandeId={id}` | Magasinier |
| Détail du contrôle | `/receptions/{id}` | tous |
| Modifier un brouillon | `GET/POST /receptions/{id}/modifier` et `/receptions/{id}` | Magasinier |
| Valider le contrôle | `POST /receptions/{id}/valider` | Magasinier |

Cycle de vie : `BROUILLON -> VALIDEE`. La migration V5 fournit un dépôt de stock
et un dépôt de quarantaine de démonstration si ces codes n'existent pas encore.

### Interface web de facturation, rapprochement et paiement

La Finance crée une facture fournisseur à partir d'un BC ayant au moins une
réception validée. Les lignes facturables sont préremplies avec les quantités
acceptées et les prix du BC, puis comparées ligne par ligne :

- quantité facturée vs quantité acceptée, prix facturé vs prix du BC ;
- tolérances `tolerance_qte_pct` et `tolerance_prix_pct` du fournisseur ;
- statut de ligne `CONFORME`, `ECART_TOLERE` ou `ECART_BLOQUE` ; le pire écart
  de la facture la place en `BLOQUEE_ECART` ;
- une facture bloquée ne peut être payée qu'après une exception motivée du
  Directeur (`EXCEPTION_AUTORISEE`) ;
- une facture validée devient payable, avec un statut de règlement recalculé
  après chaque paiement ou imputation d'avoir.

Un paiement peut couvrir plusieurs factures du même fournisseur. Le montant
total versé doit égaler la somme des affectations, dans la limite du solde de
chaque facture. Un paiement affecté ne peut pas être annulé.

| Écran | URL | Rôles concernés |
|---|---|---|
| Liste des factures | `/factures` | tous |
| Préparer une facture | `/factures/nouveau?bonCommandeId={id}` | Finance |
| Détail et rapprochement | `/factures/{id}` | tous |
| Modifier / supprimer | `GET/POST /factures/{id}/modifier`, `POST /factures/{id}/supprimer` | Finance |
| Valider une facture | `POST /factures/{id}/valider` | Finance |
| Autoriser une exception | `POST /factures/{id}/exception` | Directeur |
| Liste des paiements | `/paiements` | tous |
| Nouveau paiement | `/paiements/nouveau?factureId={id}` | Finance |
| Détail / annulation | `/paiements/{id}`, `POST /paiements/{id}/annuler` | tous / Finance |

Cycle de vie : `EN_CONTROLE -> VALIDEE` ou `EN_CONTROLE -> BLOQUEE_ECART ->
EXCEPTION_AUTORISEE`, puis `A_PAYER -> PARTIELLEMENT_PAYEE -> SOLDEE`.

### Interface web des retours et avoirs

Le Magasinier prépare un retour depuis une réception validée. Les quantités
retournables correspondent aux quantités acceptées, diminuées des retours déjà
validés sur le BC. La validation crée des mouvements `RETOUR_FOURNISSEUR`
(négatifs) et met à jour `quantite_retournee` sur les lignes du BC.

La Finance crée ensuite un avoir depuis un retour validé, une facture ou un
fournisseur. Un avoir lié à une facture est imputé immédiatement et réduit son
solde ; un avoir libre reste `DISPONIBLE` jusqu'à son imputation. Un avoir
`IMPUTE` ou `DISPONIBLE` peut être annulé, ce qui retire son effet sur la
facture.

| Écran | URL | Rôles concernés |
|---|---|---|
| Liste des retours | `/retours` | tous |
| Préparer un retour | `/retours/nouveau?receptionId={id}` | Magasinier |
| Détail / modification / validation | `/retours/{id}`, `GET/POST /retours/{id}/modifier`, `POST /retours/{id}/valider` | tous / Magasinier |
| Liste des avoirs | `/avoirs` | tous |
| Créer un avoir | `/avoirs/nouveau?retourId={id}` ou `?factureId={id}` | Finance |
| Détail / imputation / annulation | `/avoirs/{id}`, `POST /avoirs/{id}/imputer`, `POST /avoirs/{id}/annuler` | tous / Finance |

Cycle de vie d'un retour : `BROUILLON -> VALIDE`. Cycle de vie d'un avoir :
`DISPONIBLE -> IMPUTE` ou `DISPONIBLE/IMPUTE -> ANNULE`.

### Tables principales

| Domaine | Tables |
|---|---|
| Référentiel | `utilisateur`, `centre_cout`, `fournisseur`, `depot`, `article` |
| Demande d'achat | `demande_achat`, `demande_achat_ligne` |
| Consultation | `consultation`, `consultation_fournisseur`, `proforma_fournisseur`, `proforma_fournisseur_ligne` |
| Approbation | `approval_rule`, `approval_step` |
| Bon de commande | `bon_commande`, `bon_commande_ligne` |
| Réception / stock | `reception`, `receipt_line`, `mouvement_stock` |
| Facture / rapprochement | `facture_fournisseur`, `facture_fournisseur_ligne` |
| Paiement | `paiement_fournisseur`, `paiement_affectation` |
| Retour / avoir | `retour_fournisseur`, `retour_fournisseur_ligne`, `avoir_fournisseur` |
| Technique | `document_sequence`, `journal_audit` |

### Vues de pilotage

- `v_facture_solde` : montant réglé et solde restant dû par facture.
- `v_avancement_bon_commande` : quantités commandées, acceptées, facturées et
  retournées par BC.
- `v_comparaison_proforma` : totaux HT / TVA / TTC des pro-formas d'une DA.

### Règles métier intégrées

- Numérotation automatique : `DA-2026-0001`, `BC-2026-0001`, `REC-2026-0001`,
  `FF-2026-0001`, etc. via `document_sequence` et `prochain_numero_document()`.
- Seuils d'approbation paramétrables dans `/approbations/regles` : N1 ≤ 1 M Ar,
  N2 de plus de 1 M Ar à 5 M Ar, N3 au-delà, avec rôle attendu et cumul
  configurables par niveau dans `approval_rule`. Les tranches sont interprétées
  comme `(montant minimum, montant maximum]`.
- Contrôle serveur : le créateur / demandeur ne peut pas être l'approbateur
  (contrôles du service, contraintes `ck_da_separation`, `ck_bc_separation` et
  trigger `verifier_separation_approbateur`).
- Vérification budgétaire obligatoire avant approbation d'une DA ; la Finance
  peut néanmoins rejeter une demande dont le budget est insuffisant. Les autres
  rôles ne peuvent ni approuver ni rejeter avant cette vérification.
- Consultation : une seule consultation ouverte par DA
  (`ux_consultation_ouverte_par_da`) ; seuls les fournisseurs effectivement
  sollicités peuvent remettre une pro-forma ; un fournisseur ne dépose qu'un
  devis par consultation ; au moins deux offres sont requises pour clôturer.
- Une seule pro-forma retenue par DA (`ux_proforma_retenue_par_da`) : lors
  d'une nouvelle clôture, l'ancienne sélection est automatiquement retirée.
- Numérotation des consultations : `CF-2026-0001` via
  `prochain_numero_document('CONSULTATION', 'CF')`.
- Un BC approuvé ne modifie jamais le stock : seule une réception validée le fait.
- Réception : `reçu = accepté + refusé` ; seule la quantité acceptée devient
  disponible, la quarantaine est suivie dans un dépôt dédié
  (`depot.est_quarantaine`).
- Les totaux HT / TVA / TTC des BC et des factures sont recalculés par trigger.
- Prix et taux de TVA historisés dans chaque ligne de document.
- Rapprochement 3 pièces ligne par ligne avec tolérances par fournisseur
  (`tolerance_qte_pct`, `tolerance_prix_pct`) et statuts
  `NON_VERIFIE`, `CONFORME`, `ECART_TOLERE`, `ECART_BLOQUE`.
- Une même facture fournisseur ne peut pas être saisie deux fois
  (`fournisseur_id` + `numero_facture_fournisseur`).
- Paiement partiel et affectation à plusieurs factures distinctes.
- Contrôle de sur-affectation côté facture **et** côté paiement ; mise à jour
  automatique du statut (`A_PAYER`, `PARTIELLEMENT_PAYEE`, `SOLDEE`).
- Un paiement déjà affecté ne peut pas être annulé.
- Une réception validée ne peut générer qu'un seul mouvement de stock par
  article / dépôt (`ux_mouvement_origine`).
- Audit automatique des décisions d'approbation dans `journal_audit`.

### Appliquer le schéma

#### Avec Flyway (recommandé)

Flyway est exécuté automatiquement au démarrage de l'application
(`spring.flyway.enabled=true`, `spring.flyway.locations=classpath:db/migration`).
Hibernate est en mode `validate` : il vérifie le schéma sans le modifier.

Avec Spring Boot 4, l'auto-configuration Flyway se trouve dans le module
`spring-boot-flyway` ; le `pom.xml` déclare `spring-boot-starter-flyway`
(qui l'inclut avec `flyway-core`) et `flyway-database-postgresql`. La
datasource se configure par variables d'environnement :

```bash
createdb achat_stock_vente

DB_URL=jdbc:postgresql://localhost:5432/achat_stock_vente \
DB_USERNAME=postgres \
DB_PASSWORD=postgres \
./mvnw spring-boot:run
```

L'application est disponible sur <http://localhost:8080> ; la page de connexion
propose les comptes de démonstration en un clic.

#### Comptes de démonstration

La migration `V3__donnees_demonstration.sql` crée les comptes suivants. Le mot
de passe commun est `demo123` (configurable avec `APP_DEMO_PASSWORD`).

| Matricule | Nom | Rôle |
|---|---|---|
| `U-DEM` | Rakoto Demandeur | Demandeur |
| `U-ACH` | Rasoa Acheteuse | Acheteur |
| `U-COM` | Randria Finance | Finance |
| `U-APP` | Rabe Directeur | Directeur |
| `U-MAG` | Ravaka Magasinier | Magasinier |

Le matricule sert d'identifiant. Les données de démonstration sont insérées de
façon idempotente (`ON CONFLICT DO NOTHING`) : elles ne modifient pas un
référentiel existant.

La migration `V4__consultation.sql` ajoute cinq fournisseurs de démonstration
pour la consultation : `FRS-MINOT`, `FRS-OCEAN`, `FRS-COOP`, `FRS-SUD` et
`FRS-EXPRESS`, avec des délais et conditions de paiement différents. La
migration `V5__reception_depots.sql` ajoute les dépôts `DEPOT-STOCK` et
`DEPOT-QUARANTAINE`.

Scénario de test rapide : connectez-vous avec `U-DEM`, créez une demande puis
soumettez-la ; connectez-vous avec `U-COM` pour vérifier le budget et valider le
niveau 1, puis avec `U-APP` pour les niveaux direction. Le menu
**Approbations** permet de suivre la file d'attente et, avec `U-APP`, de
modifier les seuils. Connectez-vous ensuite avec `U-ACH`, ouvrez la DA approuvée
puis cliquez sur **Lancer une consultation** : choisissez au moins deux
fournisseurs, saisissez deux pro-formas, comparez les offres et clôturez en
retenant la meilleure.

#### Avec `psql`

```bash
createdb achat_stock_vente
psql -d achat_stock_vente -v ON_ERROR_STOP=1 -f migration/V1__init.sql
psql -d achat_stock_vente -v ON_ERROR_STOP=1 -f migration/V2__controles.sql
psql -d achat_stock_vente -v ON_ERROR_STOP=1 -f migration/V3__donnees_demonstration.sql
psql -d achat_stock_vente -v ON_ERROR_STOP=1 -f migration/V4__consultation.sql
psql -d achat_stock_vente -v ON_ERROR_STOP=1 -f migration/V5__reception_depots.sql
```

Après une création manuelle complète (V1 à V5), démarrez avec Flyway désactivé
ou en indiquant que le schéma est déjà en version 5 :

```bash
SPRING_FLYWAY_ENABLED=false ./mvnw spring-boot:run
# ou
SPRING_FLYWAY_BASELINE_VERSION=5 ./mvnw spring-boot:run
```

La configuration par défaut (`baseline-version=1`) est prévue pour une base dont
seule la migration V1 a été appliquée à la main. Sur une base neuve, laissez
Flyway appliquer V1, V2, V3 puis V4.

### Exemple du cours

- BC de 100 sacs à 10 000 Ar HT : 1 000 000 Ar HT, TVA 20 % = 200 000 Ar,
  TTC = 1 200 000 Ar.
- Réception de 60 sacs dont 5 refusés : 55 acceptés deviennent disponibles,
  reliquat accepté = 45.
- Facture de 60 sacs alors que 55 sont acceptés : les 5 excédentaires sont
  bloqués par le rapprochement 3 pièces (`ECART_BLOQUE`), la facture passe en
  `BLOQUEE_ECART` et n'est pas payable sans exception motivée.
- 55 sacs à 10 000 Ar : 550 000 Ar HT, TVA 20 % = 110 000 Ar,
  TTC = 660 000 Ar.
- Paiement de 300 000 Ar puis de 420 000 Ar : la facture de 720 000 Ar passe en
  `PARTIELLEMENT_PAYEE`, puis en `SOLDEE`.
