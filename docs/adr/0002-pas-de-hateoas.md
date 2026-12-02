# Pas de HATEOAS

Les réponses ne contiennent pas de liens hypermédia (`_links`, Spring HATEOAS). Les clients d'une API comme celle-ci construisent leurs URL à partir de la documentation OpenAPI et ne naviguent pas de lien en lien. Les liens alourdiraient chaque représentation et le code des contrôleurs sans bénéfice concret. Les seuls « liens » exposés sont ceux que HTTP prévoit déjà : l'en-tête `Location` après une création. C'est un choix délibéré, pas un oubli : HATEOAS ne doit pas être ajouté « pour être complet » sans un client qui en tire parti.
