package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.entities.Certificat;
import com.tenderai.tenderai_backend.mappers.CertificatMapper;
import com.tenderai.tenderai_backend.repositories.CertificatRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

@Service
public class CertificatService {
    public final CertificatRepository certificatRepository;
    private final CertificatMapper mapper;

    public CertificatService(CertificatRepository certificatRepository, CertificatMapper mapper) {
        this.certificatRepository = certificatRepository;
        this.mapper = mapper;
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

    public List<CertificatResponse> listerTous() {
        return certificatRepository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }
}
