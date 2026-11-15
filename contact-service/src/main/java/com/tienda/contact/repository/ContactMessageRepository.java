package com.tienda.contact.repository;

import com.tienda.contact.entity.ContactMessage;
import com.tienda.contact.entity.MessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    List<ContactMessage> findAllByOrderByCreatedAtDesc();

    List<ContactMessage> findAllByStatusOrderByCreatedAtDesc(MessageStatus status);
}
