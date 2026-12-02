# If-Match optionnel pour la concurrence optimiste

Chaque ressource expose sa version JPA (`@Version`) dans l'en-tête `ETag`. Sur `PUT`, `PATCH` et `DELETE`, l'en-tête `If-Match` est **vérifié s'il est présent** (412 Precondition Failed si la version a changé) mais **n'est pas exigé** (pas de 428 Precondition Required). L'exiger protégerait systématiquement contre les mises à jour perdues, mais rendrait l'API pénible à explorer avec curl ou Swagger UI, ce qui compte pour un projet d'exemple. Deux écritures réellement simultanées restent protégées par le verrouillage optimiste de JPA, qui renvoie un 409.

## Conséquences

Passer plus tard à un `If-Match` obligatoire est un changement cassant pour tous les clients qui ne l'envoient pas : il faudra le versionner (`/api/v2`) ou l'annoncer.
