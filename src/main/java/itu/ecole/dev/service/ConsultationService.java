package itu.ecole.dev.service;

import itu.ecole.dev.dto.ArticleComparaison;
import itu.ecole.dev.dto.CelluleComparaison;
import itu.ecole.dev.dto.ComparaisonConsultation;
import itu.ecole.dev.dto.ComparaisonOffre;
import itu.ecole.dev.dto.ConsultationForm;
import itu.ecole.dev.dto.ConsultationStatistiques;
import itu.ecole.dev.dto.LigneProformaForm;
import itu.ecole.dev.dto.ProformaForm;
import itu.ecole.dev.entity.BonCommande;
import itu.ecole.dev.entity.BonCommandeLigne;
import itu.ecole.dev.entity.Consultation;
import itu.ecole.dev.entity.ConsultationFournisseur;
import itu.ecole.dev.entity.DemandeAchat;
import itu.ecole.dev.entity.DemandeAchatLigne;
import itu.ecole.dev.entity.Fournisseur;
import itu.ecole.dev.entity.ProformaFournisseur;
import itu.ecole.dev.entity.ProformaFournisseurLigne;
import itu.ecole.dev.entity.Utilisateur;
import itu.ecole.dev.entity.enums.CritereConsultation;
import itu.ecole.dev.entity.enums.RoleUtilisateur;
import itu.ecole.dev.entity.enums.StatutBonCommande;
import itu.ecole.dev.entity.enums.StatutConsultation;
import itu.ecole.dev.entity.enums.StatutDemandeAchat;
import itu.ecole.dev.entity.enums.StatutSollicitation;
import itu.ecole.dev.exception.BusinessException;
import itu.ecole.dev.repository.ConsultationFournisseurRepository;
import itu.ecole.dev.repository.BonCommandeRepository;
import itu.ecole.dev.repository.ConsultationRepository;
import itu.ecole.dev.repository.DemandeAchatRepository;
import itu.ecole.dev.repository.FournisseurRepository;
import itu.ecole.dev.repository.ProformaFournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final ConsultationFournisseurRepository consultationFournisseurRepository;
    private final ProformaFournisseurRepository proformaRepository;
    private final DemandeAchatRepository demandeAchatRepository;
    private final FournisseurRepository fournisseurRepository;
    private final BonCommandeRepository bonCommandeRepository;

    public ConsultationService(ConsultationRepository consultationRepository,
                               ConsultationFournisseurRepository consultationFournisseurRepository,
                               ProformaFournisseurRepository proformaRepository,
                               DemandeAchatRepository demandeAchatRepository,
                               FournisseurRepository fournisseurRepository,
                               BonCommandeRepository bonCommandeRepository) {
        this.consultationRepository = consultationRepository;
        this.consultationFournisseurRepository = consultationFournisseurRepository;
        this.proformaRepository = proformaRepository;
        this.demandeAchatRepository = demandeAchatRepository;
        this.fournisseurRepository = fournisseurRepository;
        this.bonCommandeRepository = bonCommandeRepository;
    }

    // ------------------------------------------------------------------
    // Consultation
    // ------------------------------------------------------------------

    public List<Consultation> rechercher(StatutConsultation statut, String recherche) {
        String q = recherche == null ? null : recherche.trim();
        return consultationRepository.rechercher(statut, q);
    }

    public Consultation trouver(Integer id) {
        return consultationRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette consultation n'existe pas."));
    }

    public Optional<BonCommande> bonCommandePourDemande(Integer demandeAchatId) {
        return bonCommandeRepository.trouverPourDemande(demandeAchatId);
    }

    public Optional<Consultation> consultationPourDemande(Integer demandeAchatId) {
        return consultationRepository.findFirstByDemandeAchatIdOrderByDateCreationDesc(demandeAchatId);
    }

    public ConsultationStatistiques statistiques() {
        return new ConsultationStatistiques(
                consultationRepository.count(),
                consultationRepository.countByStatut(StatutConsultation.OUVERTE),
                consultationRepository.countByStatut(StatutConsultation.CLOTUREE),
                proformaRepository.countByConsultationIsNotNull());
    }

    public List<ConsultationFournisseur> sollicitations(Consultation consultation) {
        return consultationFournisseurRepository.findAvecFournisseur(consultation.getId());
    }

    public List<ProformaFournisseur> proformas(Consultation consultation) {
        return proformaRepository.findDetailByConsultationId(consultation.getId());
    }

    public ConsultationFournisseur sollicitation(Integer consultationId, Integer fournisseurId) {
        return chargerSollicitation(consultationId, fournisseurId);
    }

    public Fournisseur fournisseurDe(Integer consultationId, Integer fournisseurId) {
        return chargerSollicitation(consultationId, fournisseurId).getFournisseur();
    }

    public List<DemandeAchat> demandesAConsulter() {
        return consultationRepository.findDemandesAConsulter(
                StatutDemandeAchat.APPROUVE, StatutConsultation.OUVERTE);
    }

    public List<Fournisseur> fournisseursActifs() {
        return fournisseurRepository.findByActifTrue().stream()
                .sorted(Comparator.comparing(Fournisseur::getRaisonSociale))
                .toList();
    }

    public Set<Integer> fournisseursAvecDevis(Integer consultationId) {
        Set<Integer> resultat = new LinkedHashSet<>();
        for (ProformaFournisseur proforma : proformaRepository.findByConsultationId(consultationId)) {
            resultat.add(proforma.getFournisseur().getId());
        }
        return resultat;
    }

    public boolean aDejaUnDevis(Integer consultationId, Integer fournisseurId) {
        return proformaRepository.existsByConsultationIdAndFournisseurId(consultationId, fournisseurId);
    }

    // ------------------------------------------------------------------
    // Création et suivi
    // ------------------------------------------------------------------

    @Transactional
    public Consultation creer(Utilisateur acheteur, ConsultationForm form) {
        verifierAcheteur(acheteur);
        validerFormulaire(form);
        DemandeAchat demande = chargerDemandeApprouvee(form.getDemandeAchatId());

        if (consultationRepository.existsByDemandeAchatIdAndStatut(
                demande.getId(), StatutConsultation.OUVERTE)) {
            throw new BusinessException("Une consultation est déjà ouverte pour cette demande d'achat.");
        }

        List<Fournisseur> fournisseurs = chargerFournisseurs(form.getFournisseurIds(), true);

        Consultation consultation = new Consultation();
        consultation.setNumero(consultationRepository.prochainNumero());
        consultation.setDemandeAchat(demande);
        consultation.setAcheteur(acheteur);
        consultation.setDateCreation(OffsetDateTime.now());
        consultation.setDateLimite(form.getDateLimite());
        consultation.setStatut(StatutConsultation.OUVERTE);
        consultation.setCritereDecision(form.getCritereDecision());
        consultation.setCommentaire(nettoyer(form.getCommentaire()));

        for (Fournisseur fournisseur : fournisseurs) {
            ajouterSollicitation(consultation, fournisseur);
        }
        return consultationRepository.save(consultation);
    }

    public ConsultationForm preparerModification(Integer id, Utilisateur acheteur) {
        verifierAcheteur(acheteur);
        Consultation consultation = chargerConsultationOuverte(id);
        return ConsultationForm.depuis(consultation);
    }

    @Transactional
    public Consultation modifier(Integer id, Utilisateur acheteur, ConsultationForm form) {
        verifierAcheteur(acheteur);
        validerFormulaire(form);
        Consultation consultation = chargerConsultationOuverte(id);

        if (!Objects.equals(consultation.getDemandeAchat().getId(), form.getDemandeAchatId())) {
            throw new BusinessException("La demande d'achat d'une consultation ne peut pas être modifiée.");
        }

        Set<Integer> demandes = new LinkedHashSet<>(nettoyerIds(form.getFournisseurIds()));
        if (demandes.size() < 2) {
            throw new BusinessException("Sollicitez au moins deux fournisseurs pour permettre la comparaison.");
        }

        Map<Integer, ConsultationFournisseur> existantes = new LinkedHashMap<>();
        for (ConsultationFournisseur sollicitation : consultation.getSollicitations()) {
            existantes.put(sollicitation.getFournisseur().getId(), sollicitation);
        }

        // Ajout des nouveaux fournisseurs sollicités.
        for (Integer fournisseurId : demandes) {
            if (!existantes.containsKey(fournisseurId)) {
                Fournisseur fournisseur = chargerFournisseurActif(fournisseurId);
                ajouterSollicitation(consultation, fournisseur);
            }
        }

        // Retrait des fournisseurs décochés, uniquement s'ils n'ont pas remis de devis.
        List<ConsultationFournisseur> aRetirer = new ArrayList<>();
        for (ConsultationFournisseur sollicitation : existantes.values()) {
            Integer fournisseurId = sollicitation.getFournisseur().getId();
            if (!demandes.contains(fournisseurId)) {
                if (proformaRepository.existsByConsultationIdAndFournisseurId(id, fournisseurId)) {
                    throw new BusinessException("Impossible de retirer le fournisseur "
                            + sollicitation.getFournisseur().getRaisonSociale()
                            + " : une pro-forma a déjà été enregistrée.");
                }
                aRetirer.add(sollicitation);
            }
        }
        aRetirer.forEach(consultation::removeSollicitation);

        consultation.setDateLimite(form.getDateLimite());
        consultation.setCritereDecision(form.getCritereDecision());
        consultation.setCommentaire(nettoyer(form.getCommentaire()));
        return consultation;
    }

    @Transactional
    public void annuler(Integer id, Utilisateur acheteur, String motif) {
        verifierAcheteur(acheteur);
        if (motif == null || motif.isBlank()) {
            throw new BusinessException("Le motif d'annulation est obligatoire.");
        }
        Consultation consultation = chargerConsultationOuverte(id);
        consultation.setStatut(StatutConsultation.ANNULEE);
        consultation.setDateCloture(OffsetDateTime.now());
        consultation.setCloturePar(acheteur);
        consultation.setCommentaireDecision(motif.trim());
    }

    // ------------------------------------------------------------------
    // Pro-formas
    // ------------------------------------------------------------------

    public ProformaForm preparerProforma(Integer consultationId, Integer fournisseurId, Utilisateur acheteur) {
        verifierAcheteur(acheteur);
        Consultation consultation = chargerConsultationOuverte(consultationId);
        ConsultationFournisseur sollicitation = chargerSollicitation(consultationId, fournisseurId);
        Fournisseur fournisseur = sollicitation.getFournisseur();

        Optional<ProformaFournisseur> existante = proformaRepository
                .findByConsultationIdAndFournisseurId(consultationId, fournisseurId);

        ProformaForm form = existante
                .map(ProformaForm::depuis)
                .orElseGet(() -> ProformaForm.nouvelle(consultation.getDemandeAchat(), fournisseur));

        form.setConsultationId(consultation.getId());
        form.setConsultationNumero(consultation.getNumero());
        form.setFournisseurId(fournisseur.getId());
        form.setFournisseurNom(fournisseur.getRaisonSociale());
        form.setDemandeNumero(consultation.getDemandeAchat().getNumero());
        return form;
    }

    @Transactional
    public ProformaFournisseur enregistrerProforma(Integer consultationId,
                                                   Integer fournisseurId,
                                                   Utilisateur acheteur,
                                                   ProformaForm form) {
        verifierAcheteur(acheteur);
        Consultation consultation = chargerConsultationOuverte(consultationId);
        ConsultationFournisseur sollicitation = chargerSollicitation(consultationId, fournisseurId);
        Fournisseur fournisseur = sollicitation.getFournisseur();
        if (!Boolean.TRUE.equals(fournisseur.getActif())) {
            throw new BusinessException("Ce fournisseur est inactif.");
        }
        validerProforma(form);

        DemandeAchat demande = consultation.getDemandeAchat();
        if (demande.getLignes().isEmpty()) {
            throw new BusinessException("La demande d'achat ne contient aucune ligne.");
        }

        Optional<ProformaFournisseur> existante = proformaRepository
                .findByConsultationIdAndFournisseurId(consultationId, fournisseurId);
        ProformaFournisseur proforma = existante.orElseGet(ProformaFournisseur::new);
        if (existante.isEmpty()) {
            proforma.setDemandeAchat(demande);
            proforma.setFournisseur(fournisseur);
            proforma.setConsultation(consultation);
            proforma.setEstRetenue(Boolean.FALSE);
        }

        String numero = form.getNumeroProforma().trim();
        boolean numeroDejaUtilise = existante
                .map(p -> proformaRepository.existsByFournisseurIdAndNumeroProformaAndIdNot(
                        fournisseurId, numero, p.getId()))
                .orElseGet(() -> proformaRepository.existsByFournisseurIdAndNumeroProforma(
                        fournisseurId, numero));
        if (numeroDejaUtilise) {
            throw new BusinessException("Le fournisseur " + fournisseur.getRaisonSociale()
                    + " possède déjà une pro-forma portant le numéro " + numero + ".");
        }

        List<ProformaFournisseurLigne> lignes = construireLignes(form, demande);
        proforma.getLignes().clear();
        lignes.forEach(proforma::addLigne);

        proforma.setNumeroProforma(numero);
        proforma.setDateProforma(form.getDateProforma());
        if (proforma.getDateReception() == null) {
            proforma.setDateReception(LocalDate.now());
        }
        proforma.setDelaiAnnonceJours(form.getDelaiAnnonceJours());
        proforma.setNoteQualite(form.getNoteQualite());
        proforma.setConditions(nettoyer(form.getConditions()));

        sollicitation.setStatut(StatutSollicitation.REPONDU);
        return proformaRepository.save(proforma);
    }

    @Transactional
    public void supprimerProforma(Integer consultationId, Integer proformaId, Utilisateur acheteur) {
        verifierAcheteur(acheteur);
        chargerConsultationOuverte(consultationId);
        ProformaFournisseur proforma = proformaRepository.findById(proformaId)
                .orElseThrow(() -> new BusinessException("Cette pro-forma n'existe pas."));
        if (proforma.getConsultation() == null
                || !Objects.equals(proforma.getConsultation().getId(), consultationId)) {
            throw new BusinessException("Cette pro-forma n'appartient pas à la consultation.");
        }
        if (proforma.isRetenue()) {
            throw new BusinessException("Impossible de supprimer la pro-forma retenue.");
        }

        Integer fournisseurId = proforma.getFournisseur().getId();
        proformaRepository.delete(proforma);

        consultationFournisseurRepository
                .findByConsultationIdAndFournisseurId(consultationId, fournisseurId)
                .ifPresent(sollicitation -> sollicitation.setStatut(StatutSollicitation.SOLLICITE));
    }

    @Transactional
    public void changerStatutSollicitation(Integer consultationId,
                                           Integer sollicitationId,
                                           StatutSollicitation statut,
                                           Utilisateur acheteur) {
        verifierAcheteur(acheteur);
        chargerConsultationOuverte(consultationId);
        ConsultationFournisseur sollicitation = consultationFournisseurRepository
                .findByIdAndConsultationId(sollicitationId, consultationId)
                .orElseThrow(() -> new BusinessException("Ce fournisseur n'est pas sollicité dans cette consultation."));

        if (statut == null || statut == StatutSollicitation.REPONDU) {
            throw new BusinessException("Enregistrez une pro-forma pour marquer un fournisseur comme ayant répondu.");
        }
        if (statut != StatutSollicitation.SOLLICITE
                && statut != StatutSollicitation.REFUSE
                && statut != StatutSollicitation.SANS_REPONSE) {
            throw new BusinessException("Statut de sollicitation invalide.");
        }
        if (proformaRepository.existsByConsultationIdAndFournisseurId(
                consultationId, sollicitation.getFournisseur().getId())) {
            throw new BusinessException("Supprimez d'abord la pro-forma pour modifier le statut de ce fournisseur.");
        }
        sollicitation.setStatut(statut);
    }

    @Transactional
    public Consultation cloturer(Integer id,
                                 Utilisateur acheteur,
                                 Integer proformaId,
                                 String commentaireDecision) {
        verifierAcheteur(acheteur);
        Consultation consultation = chargerConsultationOuverte(id);
        if (proformaId == null) {
            throw new BusinessException("Sélectionnez la pro-forma à retenir.");
        }
        if (commentaireDecision == null || commentaireDecision.isBlank()) {
            throw new BusinessException("Indiquez le motif du choix de l'offre.");
        }

        List<ProformaFournisseur> proformas = proformaRepository.findByConsultationId(id);
        if (proformas.size() < 2) {
            throw new BusinessException("Au moins deux pro-formas sont nécessaires pour clôturer la consultation.");
        }

        ProformaFournisseur retenue = proformas.stream()
                .filter(proforma -> Objects.equals(proforma.getId(), proformaId))
                .findFirst()
                .orElseThrow(() -> new BusinessException("La pro-forma sélectionnée n'appartient pas à cette consultation."));

        // Une seule pro-forma retenue par demande d'achat : on retire l'ancienne
        // sélection éventuelle avant d'enregistrer la nouvelle.
        proformaRepository.retirerRetenues(consultation.getDemandeAchat().getId());
        retenue.setEstRetenue(Boolean.TRUE);

        consultation.setProformaRetenue(retenue);
        consultation.setStatut(StatutConsultation.CLOTUREE);
        consultation.setDateCloture(OffsetDateTime.now());
        consultation.setCloturePar(acheteur);
        consultation.setCommentaireDecision(commentaireDecision.trim());
        creerBonCommande(consultation, retenue, acheteur);
        return consultation;
    }

    private void creerBonCommande(Consultation consultation,
                                  ProformaFournisseur proforma,
                                  Utilisateur acheteur) {
        DemandeAchat demande = consultation.getDemandeAchat();
        if (demande.getStatut() != StatutDemandeAchat.APPROUVE) {
            throw new BusinessException("La demande doit être approuvée avant la création du bon de commande.");
        }
        if (bonCommandeRepository.existePourDemande(demande.getId())) {
            throw new BusinessException("Un bon de commande existe déjà pour cette demande.");
        }

        BonCommande bonCommande = new BonCommande();
        bonCommande.setNumero(bonCommandeRepository.prochainNumero());
        bonCommande.setFournisseur(proforma.getFournisseur());
        bonCommande.setAcheteur(acheteur);
        bonCommande.setDateCommande(LocalDateTime.now());
        bonCommande.setDateLivraisonPrevue(demande.getDateSouhaitee());
        bonCommande.setConditionsPaiement(proforma.getConditions() == null
                ? null : proforma.getConditions().substring(0, Math.min(100, proforma.getConditions().length())));
        bonCommande.setStatut(StatutBonCommande.APPROUVE);

        for (ProformaFournisseurLigne ligneOffre : proforma.getLignes()) {
            BonCommandeLigne ligneCommande = new BonCommandeLigne();
            ligneCommande.setDemandeAchatLigne(demande.getLignes().stream()
                    .filter(ligne -> Objects.equals(ligne.getArticle().getId(), ligneOffre.getArticle().getId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException("Une ligne de l'offre ne correspond pas à la demande.")));
            ligneCommande.setArticle(ligneOffre.getArticle());
            ligneCommande.setQuantiteCommandee(ligneOffre.getQuantite());
            ligneCommande.setPrixUnitaireHt(ligneOffre.getPrixUnitaireHt());
            ligneCommande.setTauxTva(ligneOffre.getTauxTvaEffectif());
            bonCommande.addLigne(ligneCommande);
        }
        bonCommandeRepository.save(bonCommande);
    }

    // ------------------------------------------------------------------
    // Permissions
    // ------------------------------------------------------------------

    public boolean estAcheteur(Utilisateur utilisateur) {
        return utilisateur != null && (utilisateur.getRole() == RoleUtilisateur.ACHETEUR
                || utilisateur.getRole() == RoleUtilisateur.DIRECTEUR);
    }

    public boolean peutGerer(Consultation consultation, Utilisateur utilisateur) {
        return consultation != null && consultation.isOuverte() && estAcheteur(utilisateur);
    }

    public boolean peutCloturer(Consultation consultation, Utilisateur utilisateur, int nombreOffres) {
        return peutGerer(consultation, utilisateur) && nombreOffres >= 2;
    }

    // ------------------------------------------------------------------
    // Comparaison des offres
    // ------------------------------------------------------------------

    public ComparaisonConsultation comparer(Consultation consultation,
                                            List<ProformaFournisseur> proformas) {
        DemandeAchat demande = consultation.getDemandeAchat();
        BigDecimal totalEstime = demande.getTotalHt();

        if (proformas.isEmpty()) {
            return new ComparaisonConsultation(demande, List.of(), List.of(), totalEstime, null, null);
        }

        BigDecimal meilleurTotal = proformas.stream()
                .map(ProformaFournisseur::getTotalHt)
                .min(BigDecimal::compareTo)
                .orElse(null);

        Integer meilleurDelai = proformas.stream()
                .map(ProformaFournisseur::getDelaiAnnonceJours)
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(null);

        BigDecimal meilleureNote = proformas.stream()
                .map(ProformaFournisseur::getNoteQualite)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(null);

        Map<Integer, BigDecimal> scores = new LinkedHashMap<>();
        for (ProformaFournisseur proforma : proformas) {
            scores.put(proforma.getId(), calculerScore(proforma, meilleurTotal, meilleurDelai));
        }

        List<ProformaFournisseur> classement = new ArrayList<>(proformas);
        classement.sort(Comparator
                .comparing((ProformaFournisseur p) -> scores.get(p.getId()), Comparator.reverseOrder())
                .thenComparing(ProformaFournisseur::getTotalHt)
                .thenComparing(p -> p.getFournisseur().getRaisonSociale()));

        Map<Integer, Integer> rangs = new LinkedHashMap<>();
        for (int index = 0; index < classement.size(); index++) {
            rangs.put(classement.get(index).getId(), index + 1);
        }

        Integer proformaRecommandee = determinerProformaRecommandee(
                consultation, classement, proformas, meilleurTotal, meilleurDelai, meilleureNote);

        List<ComparaisonOffre> offres = new ArrayList<>();
        for (ProformaFournisseur proforma : proformas) {
            boolean meilleurPrix = meilleurTotal != null
                    && proforma.getTotalHt().compareTo(meilleurTotal) == 0;
            boolean meilleurDelaiOffre = meilleurDelai != null
                    && Objects.equals(proforma.getDelaiAnnonceJours(), meilleurDelai);
            boolean meilleureQualiteOffre = meilleureNote != null
                    && proforma.getNoteQualite() != null
                    && proforma.getNoteQualite().compareTo(meilleureNote) == 0;

            offres.add(new ComparaisonOffre(
                    proforma,
                    proforma.getTotalHt(),
                    proforma.getTotalTtc(),
                    proforma.getTotalHt().subtract(totalEstime).setScale(2, RoundingMode.HALF_UP),
                    scores.get(proforma.getId()),
                    rangs.get(proforma.getId()),
                    meilleurPrix,
                    meilleurDelaiOffre,
                    meilleureQualiteOffre,
                    Objects.equals(proforma.getId(), proformaRecommandee)));
        }

        List<ArticleComparaison> articles = construireComparaisonArticles(demande, proformas);
        offres.sort(Comparator.comparing(ComparaisonOffre::getRang));

        BigDecimal ecartMeilleureOffre = meilleurTotal == null
                ? null
                : totalEstime.subtract(meilleurTotal).setScale(2, RoundingMode.HALF_UP);

        return new ComparaisonConsultation(demande, offres, articles, totalEstime,
                meilleurTotal, ecartMeilleureOffre);
    }

    private BigDecimal calculerScore(ProformaFournisseur proforma,
                                     BigDecimal meilleurTotal,
                                     Integer meilleurDelai) {
        BigDecimal total = proforma.getTotalHt();
        BigDecimal scorePrix = BigDecimal.ZERO;
        if (meilleurTotal != null && total.compareTo(BigDecimal.ZERO) > 0) {
            scorePrix = meilleurTotal.multiply(new BigDecimal("50"))
                    .divide(total, 4, RoundingMode.HALF_UP);
        }

        BigDecimal scoreDelai = BigDecimal.ZERO;
        if (meilleurDelai != null && proforma.getDelaiAnnonceJours() != null) {
            if (meilleurDelai == 0) {
                scoreDelai = new BigDecimal("30");
            } else {
                scoreDelai = BigDecimal.valueOf(meilleurDelai)
                        .multiply(new BigDecimal("30"))
                        .divide(BigDecimal.valueOf(proforma.getDelaiAnnonceJours()), 4, RoundingMode.HALF_UP)
                        .min(new BigDecimal("30"));
            }
        }

        BigDecimal scoreQualite = proforma.getNoteQualiteOuZero()
                .multiply(new BigDecimal("20"))
                .divide(new BigDecimal("5"), 4, RoundingMode.HALF_UP);

        return scorePrix.add(scoreDelai).add(scoreQualite)
                .setScale(1, RoundingMode.HALF_UP)
                .min(new BigDecimal("100.0"));
    }

    private Integer determinerProformaRecommandee(Consultation consultation,
                                                  List<ProformaFournisseur> classement,
                                                  List<ProformaFournisseur> proformas,
                                                  BigDecimal meilleurTotal,
                                                  Integer meilleurDelai,
                                                  BigDecimal meilleureNote) {
        CritereConsultation critere = consultation.getCritereDecision();
        if (critere == null || critere == CritereConsultation.CONDITIONS) {
            return null;
        }
        if (critere == CritereConsultation.GLOBAL) {
            return classement.isEmpty() ? null : classement.get(0).getId();
        }
        if (critere == CritereConsultation.PRIX) {
            return proformas.stream()
                    .filter(p -> meilleurTotal != null && p.getTotalHt().compareTo(meilleurTotal) == 0)
                    .map(ProformaFournisseur::getId)
                    .findFirst()
                    .orElse(null);
        }
        if (critere == CritereConsultation.DELAI) {
            return proformas.stream()
                    .filter(p -> meilleurDelai != null && Objects.equals(p.getDelaiAnnonceJours(), meilleurDelai))
                    .map(ProformaFournisseur::getId)
                    .findFirst()
                    .orElse(null);
        }
        return proformas.stream()
                .filter(p -> meilleureNote != null && p.getNoteQualite() != null
                        && p.getNoteQualite().compareTo(meilleureNote) == 0)
                .map(ProformaFournisseur::getId)
                .findFirst()
                .orElse(null);
    }

    private List<ArticleComparaison> construireComparaisonArticles(
            DemandeAchat demande, List<ProformaFournisseur> proformas) {
        List<ArticleComparaison> articles = new ArrayList<>();
        for (DemandeAchatLigne ligne : demande.getLignes()) {
            Integer articleId = ligne.getArticle().getId();
            Map<Integer, BigDecimal> prixParOffre = new LinkedHashMap<>();
            for (ProformaFournisseur proforma : proformas) {
                ProformaFournisseurLigne ligneOffre = proforma.getLignePourArticle(articleId);
                if (ligneOffre != null && ligneOffre.getPrixUnitaireHt() != null) {
                    prixParOffre.put(proforma.getId(), ligneOffre.getPrixUnitaireHt());
                }
            }
            BigDecimal meilleurPrix = prixParOffre.values().stream()
                    .min(BigDecimal::compareTo)
                    .orElse(null);

            Map<Integer, CelluleComparaison> cellules = new LinkedHashMap<>();
            for (ProformaFournisseur proforma : proformas) {
                ProformaFournisseurLigne ligneOffre = proforma.getLignePourArticle(articleId);
                if (ligneOffre == null) {
                    cellules.put(proforma.getId(), new CelluleComparaison(null, null, false));
                    continue;
                }
                boolean meilleur = meilleurPrix != null
                        && ligneOffre.getPrixUnitaireHt() != null
                        && ligneOffre.getPrixUnitaireHt().compareTo(meilleurPrix) == 0;
                cellules.put(proforma.getId(), new CelluleComparaison(
                        ligneOffre.getPrixUnitaireHt(), ligneOffre.getMontantHt(), meilleur));
            }
            articles.add(new ArticleComparaison(
                    ligne, ligne.getQuantiteDemandee(), ligne.getPrixEstimeUnitaire(), cellules));
        }
        return articles;
    }

    // ------------------------------------------------------------------
    // Validation et construction
    // ------------------------------------------------------------------

    private void validerFormulaire(ConsultationForm form) {
        if (form == null) {
            throw new BusinessException("Le formulaire est vide.");
        }
        if (form.getDemandeAchatId() == null) {
            throw new BusinessException("Choisissez la demande d'achat à consulter.");
        }
        if (form.getDateLimite() == null) {
            throw new BusinessException("Indiquez la date limite de réponse.");
        }
        if (form.getDateLimite().isBefore(LocalDate.now())) {
            throw new BusinessException("La date limite doit être aujourd'hui ou dans le futur.");
        }
        if (form.getCritereDecision() == null) {
            throw new BusinessException("Choisissez le critère de décision.");
        }
        if (form.getCommentaire() != null && form.getCommentaire().length() > 2000) {
            throw new BusinessException("Le commentaire ne peut pas dépasser 2 000 caractères.");
        }
        List<Integer> fournisseurIds = nettoyerIds(form.getFournisseurIds());
        if (fournisseurIds.size() < 2) {
            throw new BusinessException("Sollicitez au moins deux fournisseurs pour permettre la comparaison.");
        }
    }

    private void validerProforma(ProformaForm form) {
        if (form == null) {
            throw new BusinessException("Le formulaire est vide.");
        }
        if (form.getNumeroProforma() == null || form.getNumeroProforma().isBlank()) {
            throw new BusinessException("Le numéro de la pro-forma est obligatoire.");
        }
        if (form.getNumeroProforma().trim().length() > 50) {
            throw new BusinessException("Le numéro de la pro-forma ne peut pas dépasser 50 caractères.");
        }
        if (form.getDateProforma() == null) {
            throw new BusinessException("Indiquez la date de la pro-forma.");
        }
        if (form.getDateProforma().isAfter(LocalDate.now())) {
            throw new BusinessException("La date de la pro-forma ne peut pas être dans le futur.");
        }
        if (form.getDelaiAnnonceJours() == null
                || form.getDelaiAnnonceJours() < 0
                || form.getDelaiAnnonceJours() > 365) {
            throw new BusinessException("Le délai annoncé doit être compris entre 0 et 365 jours.");
        }
        if (form.getNoteQualite() == null
                || form.getNoteQualite().compareTo(BigDecimal.ZERO) < 0
                || form.getNoteQualite().compareTo(new BigDecimal("5")) > 0) {
            throw new BusinessException("La note qualité doit être comprise entre 0 et 5.");
        }
        if (form.getConditions() != null && form.getConditions().length() > 2000) {
            throw new BusinessException("Les conditions ne peuvent pas dépasser 2 000 caractères.");
        }
    }

    private List<ProformaFournisseurLigne> construireLignes(ProformaForm form, DemandeAchat demande) {
        Map<Integer, LigneProformaForm> saisies = new LinkedHashMap<>();
        for (LigneProformaForm ligne : form.getLignes()) {
            if (ligne == null) {
                continue;
            }
            if (ligne.getArticleId() == null) {
                if (ligne.getPrixUnitaireHt() != null) {
                    throw new BusinessException("Une ligne de la pro-forma ne référence aucun article.");
                }
                continue;
            }
            if (saisies.put(ligne.getArticleId(), ligne) != null) {
                throw new BusinessException("Un article apparaît plusieurs fois dans la pro-forma.");
            }
        }

        Map<Integer, DemandeAchatLigne> lignesDemande = new LinkedHashMap<>();
        for (DemandeAchatLigne ligne : demande.getLignes()) {
            lignesDemande.put(ligne.getArticle().getId(), ligne);
        }
        for (Integer articleId : saisies.keySet()) {
            if (!lignesDemande.containsKey(articleId)) {
                throw new BusinessException("Un article de la pro-forma ne figure pas dans la demande d'achat.");
            }
        }

        List<ProformaFournisseurLigne> lignes = new ArrayList<>();
        for (DemandeAchatLigne ligneDemande : demande.getLignes()) {
            LigneProformaForm saisie = saisies.get(ligneDemande.getArticle().getId());
            if (saisie == null) {
                throw new BusinessException("Renseignez un prix pour l'article "
                        + ligneDemande.getArticle().getReference() + ".");
            }
            if (saisie.getPrixUnitaireHt() == null
                    || saisie.getPrixUnitaireHt().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("Le prix de l'article "
                        + ligneDemande.getArticle().getReference()
                        + " doit être strictement supérieur à 0.");
            }

            ProformaFournisseurLigne ligne = new ProformaFournisseurLigne();
            ligne.setArticle(ligneDemande.getArticle());
            ligne.setQuantite(ligneDemande.getQuantiteDemandee());
            ligne.setPrixUnitaireHt(saisie.getPrixUnitaireHt());
            ligne.setTauxTva(ligneDemande.getTauxTva());
            lignes.add(ligne);
        }
        return lignes;
    }

    private void ajouterSollicitation(Consultation consultation, Fournisseur fournisseur) {
        ConsultationFournisseur sollicitation = new ConsultationFournisseur();
        sollicitation.setFournisseur(fournisseur);
        sollicitation.setDateSollicitation(OffsetDateTime.now());
        sollicitation.setStatut(StatutSollicitation.SOLLICITE);
        consultation.addSollicitation(sollicitation);
    }

    private List<Fournisseur> chargerFournisseurs(List<Integer> ids, boolean actifsSeulement) {
        List<Integer> propres = nettoyerIds(ids);
        if (propres.size() < 2) {
            throw new BusinessException("Sollicitez au moins deux fournisseurs pour permettre la comparaison.");
        }
        Map<Integer, Fournisseur> trouves = new LinkedHashMap<>();
        for (Fournisseur fournisseur : fournisseurRepository.findAllById(propres)) {
            trouves.put(fournisseur.getId(), fournisseur);
        }
        List<Fournisseur> resultat = new ArrayList<>();
        for (Integer id : propres) {
            Fournisseur fournisseur = trouves.get(id);
            if (fournisseur == null) {
                throw new BusinessException("Un fournisseur sélectionné n'existe pas.");
            }
            if (actifsSeulement && !Boolean.TRUE.equals(fournisseur.getActif())) {
                throw new BusinessException("Le fournisseur " + fournisseur.getRaisonSociale()
                        + " est inactif.");
            }
            resultat.add(fournisseur);
        }
        return resultat;
    }

    private Fournisseur chargerFournisseurActif(Integer id) {
        Fournisseur fournisseur = fournisseurRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Le fournisseur sélectionné n'existe pas."));
        if (!Boolean.TRUE.equals(fournisseur.getActif())) {
            throw new BusinessException("Le fournisseur " + fournisseur.getRaisonSociale() + " est inactif.");
        }
        return fournisseur;
    }

    private DemandeAchat chargerDemandeApprouvee(Integer id) {
        DemandeAchat demande = demandeAchatRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException("Cette demande d'achat n'existe pas."));
        if (demande.getStatut() != StatutDemandeAchat.APPROUVE) {
            throw new BusinessException("La consultation ne peut démarrer qu'après l'approbation de la demande.");
        }
        return demande;
    }

    private Consultation chargerConsultationOuverte(Integer id) {
        Consultation consultation = trouver(id);
        if (!consultation.isOuverte()) {
            throw new BusinessException("Cette consultation est clôturée ou annulée.");
        }
        return consultation;
    }

    private ConsultationFournisseur chargerSollicitation(Integer consultationId, Integer fournisseurId) {
        return consultationFournisseurRepository
                .findByConsultationIdAndFournisseurId(consultationId, fournisseurId)
                .orElseThrow(() -> new BusinessException(
                        "Ce fournisseur n'est pas sollicité dans cette consultation."));
    }

    private void verifierAcheteur(Utilisateur utilisateur) {
        if (!estAcheteur(utilisateur)) {
            throw new BusinessException("Cette action est réservée au rôle Acheteur.");
        }
    }

    private List<Integer> nettoyerIds(List<Integer> ids) {
        if (ids == null) {
            return List.of();
        }
        Set<Integer> uniques = new LinkedHashSet<>();
        for (Integer id : ids) {
            if (id != null) {
                uniques.add(id);
            }
        }
        return new ArrayList<>(uniques);
    }

    private String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
