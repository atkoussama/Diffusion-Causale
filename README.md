# Diffusion Causale

Plateforme de messagerie distribuée fiable et causale.

Ce projet implémente un système de communication entre nœuds distribués en Java, en garantissant la causalité des messages via des horloges vectorielles et une horloge logique de Lamport.

## Description

Chaque nœud écoute sur un port TCP local et échange des messages avec les autres nœuds du groupe. Le système assure que les messages sont délivrés dans un ordre causal correct : un message n'est consommé que lorsque toutes ses dépendances causales ont été reçues.

Le projet propose deux modes de déploiement :

- `NodeWithThreadsMain` : mode console multithread avec entrée standard et envoi vers tous les nœuds.
- `WebNodeMain` : mode web avec interface utilisateur de type chat et affichage des horloges internes.

## Composants principaux

- `Message.java` : modèle de message sérialisable contenant l'ID de l'émetteur, le payload, le timestamp de Lamport et l'horloge vectorielle.
- `Node.java` : définition d'un nœud distribué (id, host, port).
- `NetworkClient.java` : client TCP pour envoyer des messages à d'autres nœuds.
- `LamportClock.java` : horloge logique de Lamport pour ordonner les événements.
- `VectorClock.java` : horloge vectorielle pour vérifier les dépendances causales.
- `ReceiverThread.java` : écoute TCP, réception et ajout des messages dans une file d'attente.
- `ProcessorThread.java` : bufferisation et délivrance causale des messages reçus.
- `SenderThread.java` : lecture du clavier et diffusion multicast vers les autres nœuds.
- `WebNodeMain.java` : serveur HTTP + interface web pour envoyer des messages et visualiser les horloges.

## Fonctionnement

1. Un nœud démarre et crée un groupe de `nbNodes` nœuds avec `localhost` et des ports consécutifs.
2. `ReceiverThread` accepte les connexions entrantes et place les messages dans une file partagée.
3. `ProcessorThread` vérifie dans un buffer si un message peut être délivré selon l'horloge vectorielle :
   - la composante du nœud émetteur doit être la suivante (`vc[sender] == localVC[sender] + 1`),
   - toutes les autres composantes doivent être déjà vues (`msgVC[i] <= localVC[i]`).
4. Lors de l'envoi, l'horloge de Lamport est incrémentée et l'horloge vectorielle locale est mise à jour avant de diffuser le message.
5. `WebNodeMain` ajoute une interface web pour envoyer des messages et consulter l'état interne du nœud.

## Prérequis

- Java 8+ (OpenJDK ou Oracle JDK)
- Toutes les classes sont dans le package `sd`

## Compilation

Depuis le dossier `sd` :

```bash
javac sd/*.java
```

## Exécution

### Mode console multithread

Pour exécuter un nœud en mode console :

```bash
java sd.NodeWithThreadsMain <localId> <localPort> <nbNodes>
```

Exemple pour 3 nœuds :

```bash
java sd.NodeWithThreadsMain 0 5000 3
java sd.NodeWithThreadsMain 1 5001 3
java sd.NodeWithThreadsMain 2 5002 3
```

> `localPort` doit suivre la règle `localPort = basePort + localId` pour que tous les nœuds se retrouvent sur la même plage de ports.

### Mode web

Pour exécuter un nœud avec interface web :

```bash
java sd.WebNodeMain <localId> <localPort> <nbNodes> <webPort>
```

Exemple pour le nœud 0 :

```bash
java sd.WebNodeMain 0 5000 3 7000
```

Ensuite, ouvrez `http://localhost:7000` dans un navigateur pour envoyer des messages.

## Exemple de scénario

- Démarrer plusieurs nœuds sur des ports consécutifs.
- Envoyer des messages depuis la console ou l'interface web.
- Observer que les messages sont affichés et délivrés uniquement lorsque leurs dépendances causales sont satisfaites.

## Extensions possibles

- prise en charge de nœuds distants (pas seulement `localhost`),
- persistance des messages en buffer sur disque,
- routage indirect ou topologies plus complexes,
- gestion d’échecs et retransmissions.

## Notes

Le projet est une démonstration de diffusion causale en systèmes distribués, avec des composants simples pour l'envoi, la réception et le traitement causal des messages.
