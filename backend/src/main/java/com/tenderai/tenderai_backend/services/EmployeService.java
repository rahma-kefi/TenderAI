package com.tenderai.tenderai_backend.services;

import com.tenderai.tenderai_backend.dto.EmployeRequest;
import com.tenderai.tenderai_backend.dto.EmployeResponse;
import com.tenderai.tenderai_backend.entities.Employe;
import com.tenderai.tenderai_backend.entities.Poste;
import com.tenderai.tenderai_backend.exception.RessourceIntrouvableException;
import com.tenderai.tenderai_backend.mappers.EmployeMapper;
import com.tenderai.tenderai_backend.repositories.EmployeRepository;
import com.tenderai.tenderai_backend.repositories.PosteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeService {
    private final EmployeRepository employeRepository;
    private final PosteRepository posteRepository;
    private final EmployeMapper employeMapper;

    public EmployeService(EmployeRepository employeRepository, PosteRepository posteRepository, EmployeMapper employeMapper) {
        this.employeRepository = employeRepository;
        this.posteRepository = posteRepository;
        this.employeMapper = employeMapper;
    }

    public EmployeResponse creerEmployer(EmployeRequest request){
        Employe employe = employeMapper.toEntity(request);
        employe = employeRepository.save(employe);
        return employeMapper.toResponse(employe);
    }


    public List<EmployeResponse> listerTout(){
        return employeRepository.findAll().stream().map(employeMapper::toResponse).toList();
    }

    public List<EmployeResponse> listerParPoste(Long idPoste){
        return employeRepository.findByIdPoste(idPoste).stream().map(employeMapper::toResponse).toList();
    }

    public void supprimerEmploye(Long idEmploye){
        Employe employe=getOuLeve(idEmploye);
        employeRepository.delete(employe);
    }

    private Employe getOuLeve(Long idEmploye){
        return employeRepository.findById(idEmploye).orElseThrow(
                ()->new RessourceIntrouvableException("L'employé avec l'id: "+idEmploye+" n'existe pas"));
    }
}
