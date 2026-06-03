package com.crm.email.service;

import com.crm.email.model.Email;
import com.crm.email.model.Label;
import com.crm.email.repository.EmailRepository;
import com.crm.email.repository.LabelRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LabelService {

    private final LabelRepository labelRepository;
    private final EmailRepository emailRepository;

    public LabelService(LabelRepository labelRepository, EmailRepository emailRepository) {
        this.labelRepository = labelRepository;
        this.emailRepository = emailRepository;
    }

    public Label createLabel(String name, String color) {
        if (labelRepository.existsByName(name)) {
            throw new IllegalArgumentException("Label already exists: " + name);
        }

        Label label = new Label();
        label.setName(name);
        label.setColor(color);

        return labelRepository.save(label);
    }

    public List<Label> getAllLabels() {
        return labelRepository.findAll();
    }

    public Email addLabelToEmail(Long emailId, Long labelId) {
        Email email = emailRepository.findById(emailId)
                .orElseThrow(() -> new EntityNotFoundException("Email not found: " + emailId));

        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new EntityNotFoundException("Label not found: " + labelId));

        email.addLabel(label);

        return emailRepository.save(email);
    }

    public Email removeLabelFromEmail(Long emailId, Long labelId) {
        Email email = emailRepository.findById(emailId)
                .orElseThrow(() -> new EntityNotFoundException("Email not found: " + emailId));

        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new EntityNotFoundException("Label not found: " + labelId));

        email.removeLabel(label);

        return emailRepository.save(email);
    }

    public List<Label> getLabelsForEmail(Long emailId) {
        return labelRepository.findByEmailsId(emailId);
    }
}