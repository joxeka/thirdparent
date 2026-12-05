-- Los enlaces a Gmail se guardaron como /mail/u/<dirección>/#search/..., que Gmail responde con 404.
-- Pasan a /mail/?authuser=<dirección>#search/..., que abre el correo en la cuenta conectada.
UPDATE correo_leido
SET enlace = regexp_replace(enlace, '^https://mail\.google\.com/mail/u/([^/#]+)/#', 'https://mail.google.com/mail/?authuser=\1#')
WHERE enlace LIKE 'https://mail.google.com/mail/u/%';
