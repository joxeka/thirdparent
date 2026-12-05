package es.thirdparent.correo.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

import jakarta.mail.Address;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.FetchProfile;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.ContentType;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeUtility;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.MessageIDTerm;
import jakarta.mail.search.ReceivedDateTerm;

import org.springframework.stereotype.Component;

import es.thirdparent.correo.config.CorreoAjustes;

/**
 * Gmail por IMAP con contraseña de aplicación. En Gmail cada etiqueta es una carpeta IMAP; se abre siempre en
 * modo lectura (EXAMINE), así que no cambia ninguna marca del buzón. Ni el contenido de los correos ni la
 * contraseña se registran en los logs.
 */
@Component
public class ImapGmailFuente implements FuenteCorreo {

    /** Tope del texto que se envía a la IA; un correo del cole cabe de sobra. */
    static final int TEXTO_MAX = 50_000;

    private final CorreoAjustes ajustes;
    private final Clock reloj;

    public ImapGmailFuente(CorreoAjustes ajustes, Clock reloj) {
        this.ajustes = ajustes;
        this.reloj = reloj;
    }

    @Override
    public List<String> etiquetas(Buzon buzon) {
        try (Store store = abrir(buzon)) {
            List<String> nombres = new ArrayList<>();
            for (Folder f : store.getDefaultFolder().list("*")) {
                String nombre = f.getFullName();
                if ((f.getType() & Folder.HOLDS_MESSAGES) != 0 && !nombre.equalsIgnoreCase("INBOX")
                        && !nombre.startsWith("[Gmail]") && !nombre.startsWith("[Google Mail]")) {
                    nombres.add(nombre);
                }
            }
            nombres.sort(String.CASE_INSENSITIVE_ORDER);
            return nombres;
        } catch (MessagingException e) {
            throw new FuenteNoDisponibleException("No se han podido leer las etiquetas", e);
        }
    }

    @Override
    public Lote nuevos(Buzon buzon, String etiqueta, Marca marca, Instant desde) {
        try (Store store = abrir(buzon); Folder carpeta = abrirEtiqueta(store, etiqueta)) {
            UIDFolder uids = (UIDFolder) carpeta;
            long validez = uids.getUIDValidity();
            boolean seguir = marca != null && marca.uidValidity() == validez;
            Message[] mensajes = seguir
                    ? uids.getMessagesByUID(marca.ultimoUid() + 1, UIDFolder.MAXUID)
                    : carpeta.search(new ReceivedDateTerm(ComparisonTerm.GE, Date.from(desde)));
            FetchProfile perfil = new FetchProfile();
            perfil.add(FetchProfile.Item.ENVELOPE);
            perfil.add(UIDFolder.FetchProfileItem.UID);
            carpeta.fetch(mensajes, perfil);

            long ultimo = seguir ? marca.ultimoUid() : ultimoDeLaEtiqueta(carpeta, uids);
            List<CorreoEntrante> correos = new ArrayList<>();
            for (Message m : mensajes) {
                long uid = uids.getUID(m);
                if (seguir && uid <= marca.ultimoUid()) {
                    continue; // IMAP devuelve el último mensaje aunque el rango esté vacío
                }
                correos.add(convertir(m, uid, validez, buzon.direccion()));
                ultimo = Math.max(ultimo, uid);
            }
            return new Lote(correos, new Marca(validez, ultimo));
        } catch (MessagingException | IOException e) {
            throw new FuenteNoDisponibleException("No se han podido leer los correos", e);
        }
    }

    @Override
    public Optional<CorreoEntrante> uno(Buzon buzon, String etiqueta, String mensajeId) {
        try (Store store = abrir(buzon); Folder carpeta = abrirEtiqueta(store, etiqueta)) {
            UIDFolder uids = (UIDFolder) carpeta;
            Message[] encontrados = carpeta.search(new MessageIDTerm(mensajeId));
            for (Message m : encontrados) {
                if (mensajeId.equals(((MimeMessage) m).getMessageID())) {
                    return Optional.of(convertir(m, uids.getUID(m), uids.getUIDValidity(), buzon.direccion()));
                }
            }
            return Optional.empty();
        } catch (MessagingException | IOException e) {
            throw new FuenteNoDisponibleException("No se ha podido leer el correo", e);
        }
    }

    private Store abrir(Buzon buzon) throws MessagingException {
        CorreoAjustes.Imap imap = ajustes.imap();
        String protocolo = imap.ssl() ? "imaps" : "imap";
        String espera = String.valueOf(imap.tiempoMaximo().toMillis());
        Properties p = new Properties();
        p.put("mail.store.protocol", protocolo);
        p.put("mail." + protocolo + ".connectiontimeout", espera);
        p.put("mail." + protocolo + ".timeout", espera);
        p.put("mail." + protocolo + ".writetimeout", espera);
        p.put("mail." + protocolo + ".peek", "true");
        if (imap.ssl()) {
            p.put("mail.imaps.ssl.checkserveridentity", "true");
        }
        Store store = Session.getInstance(p).getStore(protocolo);
        try {
            store.connect(imap.host(), imap.puerto(), buzon.direccion(), buzon.contrasena());
        } catch (AuthenticationFailedException e) {
            throw new CredencialesRechazadasException();
        }
        return store;
    }

    private static Folder abrirEtiqueta(Store store, String etiqueta) throws MessagingException {
        Folder carpeta = store.getFolder(etiqueta);
        if (!carpeta.exists()) {
            throw new FuenteNoDisponibleException("La etiqueta ya no existe en el buzón", null);
        }
        carpeta.open(Folder.READ_ONLY);
        return carpeta;
    }

    /** UID del último correo de la etiqueta, para no volver a leer lo anterior a la fecha de inicio. */
    private static long ultimoDeLaEtiqueta(Folder carpeta, UIDFolder uids) throws MessagingException {
        int total = carpeta.getMessageCount();
        return total == 0 ? 0 : uids.getUID(carpeta.getMessage(total));
    }

    private CorreoEntrante convertir(Message m, long uid, long validez, String direccion)
            throws MessagingException, IOException {
        MimeMessage mime = (MimeMessage) m;
        String mensajeId = mime.getMessageID() != null ? mime.getMessageID() : "uid:" + validez + ":" + uid;
        Date recibido = m.getReceivedDate() != null ? m.getReceivedDate() : m.getSentDate();
        Contenido contenido = new Contenido();
        recorrer(m, contenido);
        String texto = contenido.plano.isEmpty() ? TextoPlano.deHtml(contenido.html.toString())
                : contenido.plano.toString().strip();
        if (texto.length() > TEXTO_MAX) {
            texto = texto.substring(0, TEXTO_MAX);
        }
        List<Enlace> enlaces = EnlacesDeArchivos.buscar(contenido.html.toString(), contenido.plano.toString(),
                ajustes.dominiosEnlaces());
        return new CorreoEntrante(uid, mensajeId, recibido == null ? reloj.instant() : recibido.toInstant(),
                m.getSubject(), texto, contenido.adjuntos, enlace(direccion, mensajeId), enlaces, remitente(m));
    }

    /** La dirección del primer remitente, en minúsculas; {@code null} si no hay o no se entiende. */
    static String remitente(Message m) throws MessagingException {
        Address[] de = m.getFrom();
        if (de == null || de.length == 0 || !(de[0] instanceof InternetAddress d)
                || d.getAddress() == null || d.getAddress().isBlank()) {
            return null;
        }
        String direccion = d.getAddress().strip().toLowerCase(Locale.ROOT);
        return direccion.length() > 320 ? null : direccion;
    }

    /**
     * Enlace que abre el correo en Gmail buscándolo por su Message-ID, en la cuenta conectada. La cuenta va en
     * {@code authuser}: Gmail responde 404 a {@code /mail/u/<dirección>/}.
     */
    static String enlace(String direccion, String mensajeId) {
        String id = mensajeId.replaceAll("^<|>$", "");
        return "https://mail.google.com/mail/?authuser=" + URLEncoder.encode(direccion, StandardCharsets.UTF_8)
                + "#search/rfc822msgid%3A" + URLEncoder.encode(id, StandardCharsets.UTF_8);
    }

    private static final class Contenido {
        final StringBuilder plano = new StringBuilder();
        final StringBuilder html = new StringBuilder();
        final List<Adjunto> adjuntos = new ArrayList<>();
    }

    private void recorrer(Part parte, Contenido contenido) throws MessagingException, IOException {
        if (parte.isMimeType("multipart/*")) {
            Multipart multi = (Multipart) parte.getContent();
            for (int i = 0; i < multi.getCount(); i++) {
                recorrer(multi.getBodyPart(i), contenido);
            }
        } else if (parte.isMimeType("message/rfc822") && parte.getContent() instanceof Part reenviado) {
            recorrer(reenviado, contenido);
        } else if (esAdjunto(parte)) {
            contenido.adjuntos.add(adjunto(parte));
        } else if (parte.isMimeType("text/plain")) {
            contenido.plano.append(parte.getContent()).append('\n');
        } else if (parte.isMimeType("text/html")) {
            contenido.html.append(parte.getContent()).append('\n');
        }
    }

    private static boolean esAdjunto(Part parte) throws MessagingException {
        return Part.ATTACHMENT.equalsIgnoreCase(parte.getDisposition())
                || (parte.getFileName() != null && !parte.isMimeType("text/*"))
                || parte.isMimeType("application/*") || parte.isMimeType("image/*");
    }

    private Adjunto adjunto(Part parte) throws MessagingException, IOException {
        String tipo = new ContentType(parte.getContentType()).getBaseType().toLowerCase(Locale.ROOT);
        String nombre = nombre(parte);
        long maximo = ajustes.tamanoMaximoAdjunto().toBytes();
        try (InputStream entrada = parte.getInputStream()) {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] trozo = new byte[8192];
            long leidos = 0;
            int n;
            while ((n = entrada.read(trozo)) != -1) {
                leidos += n;
                if (leidos <= maximo) {
                    salida.write(trozo, 0, n);
                }
            }
            return new Adjunto(nombre, tipo, leidos, leidos <= maximo ? salida.toByteArray() : null);
        }
    }

    private static String nombre(Part parte) throws MessagingException {
        String nombre = parte.getFileName();
        if (nombre == null) {
            return "adjunto sin nombre";
        }
        try {
            return MimeUtility.decodeText(nombre);
        } catch (UnsupportedEncodingException e) {
            return nombre;
        }
    }
}

