D'après les diapositives du cours (notamment la slide **Cartographie des flux**), le flux du module **Achats** se déroule en **6 grandes étapes** chronologiques :

1. **Demande d'achat (DA)** : Le demandeur exprime son besoin (article, quantité, date souhaitée, centre de coût et justification), et la finance vérifie la disponibilité budgétaire.
2. **Consultation / Pro-forma fournisseur** : L'acheteur sollicite plusieurs fournisseurs, collecte leurs devis (pro-formas) et compare les prix, délais, qualités et conditions.
3. **Approbation (Workflow)** : La demande passe par un circuit de validation selon des seuils de montant configurables (ex. N1 $\le$ 1 M Ar, N2 $\le$ 5 M Ar, N3 $>$ 5 M Ar), avec un approbateur obligatoirement différent du créateur.
4. **Bon de commande (BC)** : Une fois approuvée, la DA est transformée en BC envoyé au fournisseur retenu (engagement ferme, sans impact sur le stock physique).
5. **Réception et contrôle qualité** : À l'arrivée de la livraison, le magasinier compare le BC, le bon de livraison (BL) et les sacs réellement reçus. Il distingue les quantités **acceptées** (qui entrent en stock disponible) des quantités **refusées** (quarantaine ou retour) et gère les éventuels reliquats. ✅ Interface de réception, contrôle, quarantaine et mouvements de stock implémentés.
6. **Facturation, rapprochement (3-way match) et paiement** :
* Contrôle à 3 pièces comparant ligne par ligne le **BC**, la **réception acceptée** et la **facture fournisseur** (blocage en cas d'écart hors tolérance).
* Gestion des éventuels **retours fournisseur** et **avoirs**.
* Règlement de la facture (paiement total ou partiel) faisant passer son statut de *À payer* à *Partiellement payée* puis *Soldée*.




