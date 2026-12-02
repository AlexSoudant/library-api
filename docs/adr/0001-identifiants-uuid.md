# Identifiants UUID plutôt qu'auto-incrémentés

Les ressources sont identifiées par des UUID générés par l'application (Hibernate, au `persist`) plutôt que par une séquence PostgreSQL. Un identifiant séquentiel dans une URL révèle le volume de données et se devine (`/books/42` invite à essayer `/books/43`). Il oblige aussi à passer par la base pour obtenir un identifiant. En contrepartie, on accepte des index un peu plus gros et des URL plus longues. Changer de type d'identifiant une fois l'API publiée casserait tous les clients : c'est ce qui rend ce choix difficile à défaire.
