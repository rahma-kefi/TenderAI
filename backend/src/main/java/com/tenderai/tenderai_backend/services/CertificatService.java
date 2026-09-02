package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.CertificatDetailResponse;
import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.entities.Certificat;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.mappers.CertificatMapper;
import com.tenderai.tenderai_backend.repositories.CertificatRepository;
import com.tenderai.tenderai_backend.repositories.EmployeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CertificatService {
    public final CertificatRepository certificatRepository;
    private final CertificatMapper mapper;
    private final EmployeRepository employeRepository;

    public CertificatService(CertificatRepository certificatRepository,
                             CertificatMapper mapper,
                             EmployeRepository employeRepository) {
        this.certificatRepository = certificatRepository;
        this.mapper = mapper;
        this.employeRepository = employeRepository;
    }

    public boolean estValide(Certificat certificat){
        return certificat.getDateExpiration()==null || !certificat.getDateExpiration().isBefore(LocalDate.now());
    }

    public CertificatResponse creer(CertificatRequest req, MultipartFile fichier) {
        byte[] contenu;
        try{
            contenu= fichier.getBytes();
        }catch(IOException e){
            throw new UncheckedIOException("Lecture du fichier téléversé impossible", e);
        }
        Certificat c = mapper.toEntity(req);
        c.setContenuDocument(contenu);
        c.setDocumentType(fichier.getContentType());
        c.setNomDocument(fichier.getOriginalFilename());
        c = certificatRepository.save(c);
        return mapper.toResponse(c);
    }

    public Certificat trouverParId(Long id) {
        return certificatRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificat introuvable"));
    }

    public List<CertificatResponse> listerTous() {
        return certificatRepository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }

    //Renvoie les certificats avec le nom de l'employé inclus directement.
    @Transactional(readOnly = true)
    public List<CertificatDetailResponse> listerAvecEmployes() {
        List<Certificat> certificats = certificatRepository.findAll();

        // Charge tous les employés concernés en une seule requête
        Map<Long, Employe> employesParId = employeRepository.findAll().stream()
                .collect(Collectors.toMap(Employe::getIdEmploye, e -> e));

        return certificats.stream().map(c -> {
            Employe emp = employesParId.get(c.getIdEmploye());
            return new CertificatDetailResponse(
                    c.getIdCertificat(),
                    c.getIdEmploye(),
                    emp != null ? emp.getNom() : "—",
                    emp != null ? emp.getPrenom() : "",
                    c.getNom(),
                    c.getOrganisme(),
                    c.getReference(),
                    c.getNomDocument(),
                    c.getDocumentType(),
                    c.getDateExpiration()
            );
        }).toList();
    }
}

