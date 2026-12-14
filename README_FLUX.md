# Flux des achats, du stock et du paiement

Ce document décrit le parcours d'un achat dans l'application, depuis l'expression
du besoin jusqu'au règlement du fournisseur. Toutes les étapes du flux disposent
désormais d'un écran web adossé aux règles métier et aux contraintes de la base.

## Vue d'ensemble

```mermaid
flowchart TD
    A[Besoin d'achat] --> B[DA en brouillon]
    B --> C[Soumission de la DA]
    C --> D{Budget vérifié par la Finance ?}
    D -- Non / budget insuffisant --> X[Correction ou rejet motivé]
    D -- Oui --> E[Approbations N1 / N2 / N3 requises]
    E -- Rejet --> X
    E -- Toutes approuvées --> F[DA approuvée]
    F --> G[Consultation de fournisseurs]
    G --> H[Collecte des pro-formas]
    H --> I[Comparaison des offres]
    I --> J[Choix motivé d'une offre]
    J --> K[Création du BC approuvé]
    K --> L[Livraison et contrôle qualité]
    L --> M{Réception validée ?}
    M -- Non --> L
    M -- Oui --> N[Quantité acceptée ajoutée au stock]
    N --> O[Facture fournisseur]
    O --> P[Rapprochement BC / réception / facture]
    P -- Écart bloquant --> Q[Blocage ou exception autorisée]
    P -- Conforme ou toléré --> R[Facture payable]
    Q --> R
    R --> S[Paiement total ou partiel]
    S --> T{Solde restant ?}
    T -- Oui --> S
    T -- Non --> U[Facture soldée]
    L -. Quantité refusée .-> V[Quarantaine, retour ou avoir]
    V -.-> O
```

Dans le fonctionnement actuel, la Finance vérifie le budget et le circuit
d'approbation avant que l'acheteur puisse lancer une consultation. La consultation
ne peut donc être créée que pour une DA approuvée.

## Étapes et responsabilités

| Étape | Responsable principal | Opérations et règles |
|---|---|---|
| 1. Demande d'achat | Demandeur | Décrire le besoin, le centre de coût, la date souhaitée et les articles. Le demandeur peut modifier ou supprimer son brouillon. |
| 2. Budget et approbation | Finance, puis approbateurs | La Finance compare le total HT au budget disponible. La demande suit ensuite les niveaux configurés. Le créateur ne peut pas approuver sa propre demande. |
| 3. Consultation | Acheteur | Solliciter au moins deux fournisseurs, saisir les pro-formas et comparer les prix, délais, qualité et conditions. La clôture requiert au moins deux offres et un motif de choix. |
| 4. Bon de commande | Acheteur | À la clôture de la consultation, l'offre retenue est transformée en BC approuvé. Le BC engage l'entreprise auprès du fournisseur, sans modifier le stock. |
| 5. Réception et qualité | Magasinier | Comparer le BC et le bon de livraison aux quantités reçues. Ventiler chaque ligne entre quantité acceptée et refusée. Seule la réception validée déclenche l'entrée en stock de la quantité acceptée. |
| 6. Facture, rapprochement et paiement | Finance / comptabilité | Rapprocher le BC, les quantités réceptionnées et la facture. Une facture avec écart bloquant ne peut pas être payée sans exception autorisée. Les paiements peuvent être partiels. |

## Cycle des documents

### Demande d'achat

```text
BROUILLON -> SOUMIS -> APPROUVE
                    -> REJETE
```

La vérification budgétaire est obligatoire avant l'approbation. Les seuils et
rôles des approbateurs sont configurés dans **Approbations > Règles**. Un rejet
doit être motivé.

### Consultation et pro-formas

```text
OUVERTE -> CLOTUREE
        -> ANNULEE
```

Une consultation ouverte est rattachée à une DA approuvée. Les pro-formas
reprennent les articles et les quantités de la DA. À la clôture, l'acheteur
retient une offre et saisit le motif de sa décision. L'application crée alors
le BC avec le fournisseur, les prix et les conditions de l'offre retenue.

### Bon de commande

Le chemin standard crée un BC directement au statut `APPROUVE` au moment où
l'acheteur clôture la consultation. L'écran **Bons de commande** permet aussi
de préparer un brouillon depuis une DA approuvée sans BC existant. Ce brouillon
peut être modifié ou supprimé par un acheteur tant qu'il n'est pas utilisé par
une réception ou une facture. Les BC approuvés sont consultables, mais non
modifiables depuis cette interface.

Les valeurs de statut prévues dans le modèle sont `BROUILLON`, `SOUMIS`,
`APPROUVE`, `PARTIELLEMENT_RECU`, `CLOTURE` et `ANNULE`. Le passage du BC aux
statuts de réception et de clôture n'est pas encore piloté par une interface.

### Réception

```text
BROUILLON -> VALIDEE
```

Pour chaque ligne, la règle de quantité est :

```text
quantité reçue = quantité acceptée + quantité refusée
```

La validation de la réception est l'événement qui met à jour le stock. Les
quantités refusées peuvent être dirigées vers la quarantaine et faire l'objet
d'un retour fournisseur.

### Facture et paiement

La facture est rapprochée ligne par ligne avec le BC et la réception acceptée.
Les tolérances de quantité et de prix sont portées par le fournisseur.

```text
Validation : EN_CONTROLE -> VALIDEE
                         -> BLOQUEE_ECART
                         -> EXCEPTION_AUTORISEE

Paiement : A_PAYER -> PARTIELLEMENT_PAYEE -> SOLDEE
```

Un avoir peut être disponible, imputé ou annulé. Un paiement peut être affecté
partiellement et réparti entre plusieurs factures, dans la limite des montants
restant dus.

## Effet sur le stock

| Opération | Effet sur le stock physique |
|---|---|
| Création ou approbation d'une DA | Aucun |
| Consultation et pro-forma | Aucun |
| Création / approbation d'un BC | Aucun |
| Réception en brouillon | Aucun |
| Validation d'une réception | Rend les quantités acceptées disponibles ; enregistre les refusées dans le dépôt de quarantaine |
| Retour fournisseur validé | Diminue le stock concerné selon les mouvements enregistrés |

## État de l'implémentation

| Domaine | Disponibilité actuelle |
|---|---|
| Demandes d'achat et approbations | Interface web et règles métier disponibles |
| Consultations et pro-formas | Interface web disponible ; la clôture génère le BC |
| Bons de commande | Liste, détail et gestion des brouillons disponibles ; les BC issus d'une consultation sont approuvés automatiquement |
| Réceptions et contrôle qualité | Écran et services disponibles pour les brouillons, le contrôle BL, l'acceptation/refus, la quarantaine et la validation des mouvements de stock |
| Factures et rapprochement | Écran et services disponibles : création depuis un BC réceptionné, rapprochement 3 pièces avec tolérances fournisseur, validation Finance et exception Directeur |
| Paiements | Écran et services disponibles : règlement partiel ou multi-factures, recalcul du solde et du statut de paiement, annulation d'un paiement non affecté |
| Retours et avoirs | Écran et services disponibles : retour depuis une réception validée avec mouvement de stock, avoir disponible ou imputé à une facture |

Les statuts et contrôles décrits ci-dessus sont désormais pilotés par les écrans
correspondants, dans les limites des rôles indiqués.

## Écrans principaux

| Fonction | URL |
|---|---|
| Demandes d'achat | `/demandes-achat` |
| Approbations et règles | `/approbations` et `/approbations/regles` |
| Consultations fournisseurs | `/consultations` |
| Bons de commande | `/bons-commande` |
| Réceptions et contrôle qualité | `/receptions` |
| Factures et rapprochement 3 pièces | `/factures` |
| Paiements fournisseurs | `/paiements` |
| Retours fournisseurs | `/retours` |
| Avoirs fournisseurs | `/avoirs` |

Pour les migrations, les comptes de démonstration et le démarrage de
l'application, voir le [README principal](README.md).
