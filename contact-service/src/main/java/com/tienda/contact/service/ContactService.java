package com.tienda.contact.service;

import com.tienda.contact.dto.ContactDtos.ContactRequest;
import com.tienda.contact.dto.ContactDtos.ContactResponse;
import com.tienda.contact.entity.ContactMessage;
import com.tienda.contact.entity.MessageStatus;
import com.tienda.contact.exception.ResourceNotFoundException;
import com.tienda.contact.repository.ContactMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactMessageRepository contactMessageRepository;

    @Transactional
    public ContactResponse submit(ContactRequest request) {
        ContactMessage entity = ContactMessage.builder()
                .name(request.name().trim())
                .email(request.email().trim().toLowerCase())
                .phone(request.phone() != null ? request.phone().trim() : null)
                .subject(request.subject().trim())
                .message(request.message().trim())
                .status(MessageStatus.UNREAD)
                .build();

        return toResponse(contactMessageRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> findAll(MessageStatus status) {
        List<ContactMessage> messages = status != null
                ? contactMessageRepository.findAllByStatusOrderByCreatedAtDesc(status)
                : contactMessageRepository.findAllByOrderByCreatedAtDesc();

        return messages.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ContactResponse markAsRead(Long id) {
        ContactMessage message = contactMessageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mensaje de contacto no encontrado con id: " + id));
        message.setStatus(MessageStatus.READ);
        return toResponse(contactMessageRepository.save(message));
    }

    @Transactional
    public void delete(Long id) {
        ContactMessage message = contactMessageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mensaje de contacto no encontrado con id: " + id));
        contactMessageRepository.delete(message);
    }

    private ContactResponse toResponse(ContactMessage entity) {
        return new ContactResponse(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getSubject(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}
