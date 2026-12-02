# Bibliothèque

Catalogue d'une bibliothèque : les auteurs et les livres qu'ils ont écrits.

## Langage

**Auteur** (`Author`) :
Personne qui a écrit un ou plusieurs livres du catalogue. Un auteur peut exister sans livre.
_À éviter_ : écrivain, contributeur

**Livre** (`Book`) :
Œuvre publiée, identifiée de façon unique par son ISBN, écrite par exactement un auteur.
_À éviter_ : ouvrage, titre (le titre est un attribut du livre), exemplaire

**ISBN** :
Identifiant international d'un livre, toujours sous sa forme ISBN-13 : 13 chiffres sans séparateur, commençant par 978 ou 979. Deux livres ne partagent jamais le même ISBN.
_À éviter_ : référence, code-barre, ISBN-10

**Année de publication** (`publicationYear`) :
Année de première parution du livre. Facultative, jamais dans le futur.
_À éviter_ : date de sortie, date d'édition

**Exemplaire** :
Hors périmètre. Un exemplaire physique d'un livre n'est pas modélisé ; le catalogue ne connaît que des livres.

**Emprunt** :
Hors périmètre pour l'instant.
