package com.example.correoapi.service;

import java.io.IOException;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Servicio encargado de gestionar la construcción y envío de correos electrónicos
 * mediante el protocolo SMTP utilizando JavaMailSender.
 */
@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String remitenCorreo;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Envía un correo electrónico con un archivo adjunto obligatorio.
     *
     * @param destinatario Dirección de correo electrónico de destino.
     * @param asunto       Título o asunto del correo.
     * @param cuerpo       Contenido textual del mensaje.
     * @param archivo      Archivo adjunto recibido en la petición HTTP.
     * @throws MessagingException Si ocurre un error en la construcción o envío MIME.
     * @throws IOException        Si ocurre un error al leer los bytes del archivo adjunto.
     */
    public void enviarCorreoConAdjunto(String destinatario, String asunto, String cuerpo, MultipartFile archivo)
            throws MessagingException, IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo adjunto es obligatorio y no puede estar vacío.");
        }

        // Crear instancia de MimeMessage para soportar contenido multiparte
        MimeMessage mensaje = mailSender.createMimeMessage();

        // true indica que es un mensaje multipart (texto + adjunto) y UTF-8 evita problemas con acentos
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

        helper.setFrom(remitenCorreo);
        helper.setTo(destinatario);
        helper.setSubject(asunto);
        helper.setText(cuerpo, false); // Cambiar a true si se envía contenido HTML

        // Obtener el nombre original y adjuntar los bytes del archivo
        String nombreArchivo = Objects.requireNonNullElse(archivo.getOriginalFilename(), "adjunto");
        helper.addAttachment(nombreArchivo, new ByteArrayResource(archivo.getBytes()));

        // Ejecutar el envío a través del servidor SMTP configurado
        mailSender.send(mensaje);
    }
}