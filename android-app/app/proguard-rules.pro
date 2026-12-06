# Règles R8 de l'appli (voir build.gradle.kts, isMinifyEnabled).
#
# Les classes nommées dans le manifeste (activités, récepteur du widget) et la
# tâche de fond (RafraichirWorker, créée par WorkManager) sont déjà gardées par
# les règles d'Android et de WorkManager : rien à ajouter pour elles.

# En cas de plantage, garder les numéros de ligne dans les traces d'erreur
# (les noms de classes restent raccourcis ; le fichier mapping.txt de la
# fabrication permet de les retrouver).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
