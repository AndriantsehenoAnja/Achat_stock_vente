package itu.ecole.dev.entity;

import itu.ecole.dev.entity.enums.StatutRetourFournisseur;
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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "retour_fournisseur")
public class RetourFournisseur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    private Fournisseur fournisseur;

    @ManyToOne
    @JoinColumn(name = "reception_id")
    private Reception reception;

    @Column(name = "date_retour", nullable = false)
    private LocalDateTime dateRetour;

    @Column(name = "motif", nullable = false, columnDefinition = "TEXT")
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutRetourFournisseur statut = StatutRetourFournisseur.BROUILLON;

    @OneToMany(mappedBy = "retourFournisseur", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RetourFournisseurLigne> lignes = new ArrayList<>();

    public void addLigne(RetourFournisseurLigne ligne) {
        lignes.add(ligne);
        ligne.setRetourFournisseur(this);
    }

    public void removeLigne(RetourFournisseurLigne ligne) {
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

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    public Reception getReception() {
        return reception;
    }

    public void setReception(Reception reception) {
        this.reception = reception;
    }

    public LocalDateTime getDateRetour() {
        return dateRetour;
    }

    public void setDateRetour(LocalDateTime dateRetour) {
        this.dateRetour = dateRetour;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public StatutRetourFournisseur getStatut() {
        return statut;
    }

    public void setStatut(StatutRetourFournisseur statut) {
        this.statut = statut;
    }

    public List<RetourFournisseurLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<RetourFournisseurLigne> lignes) {
        this.lignes = lignes;
    }
}
