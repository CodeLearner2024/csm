# Déploiement Render

1. Pousse le projet dans un dépôt GitHub.
2. Dans Render, choisis **New > Blueprint** et connecte ce dépôt. Render détectera `render.yaml` et créera le service `clubsport`.
3. Renseigne `CLUB_ADMIN_PASSWORD` comme variable secrète dans Render avant le premier déploiement. Le nom de connexion est `admin` par défaut ; tu peux le modifier avec `CLUB_ADMIN_USERNAME`.
4. Une fois le service lié au dépôt, chaque commit poussé sur la branche suivie déclenche automatiquement un nouveau déploiement.

Le service est configuré sur l’offre gratuite. La base H2 est stockée sous `/tmp`, sur le disque éphémère de l’instance : ses données peuvent être perdues lors d’un redémarrage ou d’un nouveau déploiement. La console H2 est désactivée sur ce profil.
