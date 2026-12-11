package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutReception;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reception")
public class Reception {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "bon_commande_id", nullable = false)
    private BonCommande bonCommande;

    @Column(name = "numero_bl_fournisseur", nullable = false, length = 50)
    private String numeroBlFournisseur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "magasinier_id", nullable = false)
    private Utilisateur magasinier;

    @Column(name = "date_reception", nullable = false)
    private LocalDateTime dateReception;

    @Column(name = "date_validation")
    private OffsetDateTime dateValidation;

    @ManyToOne
    @JoinColumn(name = "validee_par_id")
    private Utilisateur valideePar;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutReception statut = StatutReception.BROUILLON;

    @OneToMany(mappedBy = "reception", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceiptLine> lignes = new ArrayList<>();

    public void addLigne(ReceiptLine ligne) {
        lignes.add(ligne);
        ligne.setReception(this);
    }

    public void removeLigne(ReceiptLine ligne) {
        lignes.remove(ligne);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public BonCommande getBonCommande() {
        return bonCommande;
    }

    public void setBonCommande(BonCommande bonCommande) {
        this.bonCommande = bonCommande;
    }

    public String getNumeroBlFournisseur() {
        return numeroBlFournisseur;
    }

    public void setNumeroBlFournisseur(String numeroBlFournisseur) {
        this.numeroBlFournisseur = numeroBlFournisseur;
    }

    public Utilisateur getMagasinier() {
        return magasinier;
    }

    public void setMagasinier(Utilisateur magasinier) {
        this.magasinier = magasinier;
    }

    public LocalDateTime getDateReception() {
        return dateReception;
    }

    public void setDateReception(LocalDateTime dateReception) {
        this.dateReception = dateReception;
    }

    public OffsetDateTime getDateValidation() { return dateValidation; }

    public void setDateValidation(OffsetDateTime dateValidation) { this.dateValidation = dateValidation; }

    public Utilisateur getValideePar() { return valideePar; }

    public void setValideePar(Utilisateur valideePar) { this.valideePar = valideePar; }

    public StatutReception getStatut() {
        return statut;
    }

    public void setStatut(StatutReception statut) {
        this.statut = statut;
    }

    public List<ReceiptLine> getLignes() {
        return lignes;
    }

    public void setLignes(List<ReceiptLine> lignes) {
        this.lignes = lignes;
    }
}
