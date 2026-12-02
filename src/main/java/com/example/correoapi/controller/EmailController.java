package com.example.correoapi.controller;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.correoapi.service.EmailService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/email")
@Validated
@Tag(name = "Gestión de Correos", description = "Endpoints para el envío de correos electrónicos mediante SMTP")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @Operation(
            summary = "Enviar correo electrónico con archivo adjunto",
            description = "Envía un correo electrónico a través de Gmail SMTP. Requiere destinatario, asunto, cuerpo y exactamente un archivo adjunto en formato multipart/form-data."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Correo electrónico enviado exitosamente",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(example = "{\"mensaje\": \"Correo enviado correctamente a destino@ejemplo.com\"}"))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parámetros inválidos, correo mal formado o archivo adjunto faltante/vacío",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(example = "{\"error\": \"El archivo adjunto es obligatorio y no puede estar vacío.\"}"))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor o fallo de autenticación/conexión con SMTP de Gmail",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(example = "{\"error\": \"Error al enviar el correo: Authentication failed\"}"))
            )
    })
    @PostMapping(value = "/send", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> enviarCorreo(
            @Parameter(description = "Dirección de correo del destinatario", required = true, example = "destinatario@ejemplo.com")
            @RequestParam("destinatario") @NotBlank(message = "El destinatario es obligatorio") @Email(message = "Formato de correo inválido") String destinatario,

            @Parameter(description = "Asunto del correo electrónico", required = true, example = "Reporte Mensual")
            @RequestParam("asunto") @NotBlank(message = "El asunto es obligatorio") String asunto,

            @Parameter(description = "Cuerpo o contenido del mensaje", required = true, example = "Adjunto el documento solicitado.")
            @RequestParam("cuerpo") @NotBlank(message = "El cuerpo del mensaje es obligatorio") String cuerpo,

            @Parameter(description = "Archivo adjunto obligatorio (PDF, imagen, documento, etc.)", required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE))
            @RequestPart("archivo") MultipartFile archivo
    ) {
        try {
            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "El archivo adjunto es obligatorio y no puede estar vacío."));
            }

            emailService.enviarCorreoConAdjunto(destinatario, asunto, cuerpo, archivo);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Correo enviado correctamente a " + destinatario,
                    "archivoAdjunto", Objects.requireNonNullElse(archivo.getOriginalFilename(), "archivo")
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        } catch (MessagingException | IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al procesar o enviar el correo: " + e.getMessage()));
        }
    }
}