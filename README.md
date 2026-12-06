# Actually 1.1

App Android (Kotlin + Jetpack Compose), Android 10+ (minSdk 29).

## Lancer
1. Android Studio (Ladybug ou plus récent) → **Open** → dossier `Actually`.
2. Laisser Gradle synchroniser.
3. Brancher un téléphone (débogage USB) ou lancer un émulateur → ▶ Run.

## Fonctionnement
- 1er lancement : choix des centres d'intérêt.
- **Moi** : fournisseur (Gemini / Claude / OpenAI), clé API → l'app charge la liste des
  modèles disponibles pour ta clé ; tu en touches un et tu peux le « Tester ».
- **Accueil** : onglets Pour toi / Signets, filtre par sujet, cartes avec sources numérotées.
- Soleil / lune en haut : thème clair ↔ sombre (réglage Système / Clair / Sombre dans Moi).
- Bouton + : ajouter ou retirer des sujets.

## Où modifier quoi
- Prompt, appels API, liste des modèles : `data/NewsClient.kt`
- Couleurs / typographie : `ui/Theme.kt`
- Écrans : `ui/Home.kt`, `ui/Profile.kt`, `ui/App.kt`
