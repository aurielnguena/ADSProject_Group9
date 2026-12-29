# Assignment 03 : réponses (Tasks 3.1 et 3.4)

## Task 3.1 Préparation

### 1. Combien de ports faut-il pour le banc de registres ?

Il faut **3 ports** : 2 ports de lecture et 1 port d'écriture.

Dans un pipeline, les étages travaillent en même temps. Pendant que l'étage ID lit `rs1` et `rs2` d'une instruction, l'étage WB écrit `rd` d'une instruction plus ancienne. Ces trois accès arrivent dans le même cycle. Dans un processeur multi-cycle, la lecture et l'écriture se font dans des cycles différents, donc on pourrait partager les ports.

### 2. Quelles combinaisons d'instructions posent problème ici, mais pas dans un processeur multi-cycle ?

Ce sont les dépendances **RAW** (Read After Write) : une instruction lit un registre qu'une instruction juste avant doit encore écrire.

```
ADDI x1, x0, 11
ADD  x3, x1, x0     // lit encore l'ancienne valeur de x1
```

| Cycle | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| `ADDI x1, x0, 11` | IF | ID | EX | MEM | **WB** (écrit x1) | |
| `ADD x3, x1, x0` | | IF | **ID** (lit x1) | EX | MEM | WB |

`ADD` lit `x1` au cycle 3, mais `x1` est écrit seulement à la fin du cycle 5. Notre banc de registres donne encore l'ancienne valeur pendant le cycle de l'écriture. Le problème existe donc si l'instruction qui lit arrive **1, 2 ou 3 instructions** après celle qui écrit. À partir de 4 instructions de distance (3 NOP entre les deux), le résultat est correct.

Un processeur multi-cycle termine chaque instruction avant de commencer la suivante, donc il n'a pas ce problème.

Les autres dépendances ne posent pas de problème ici :

- **WAW** (deux écritures dans le même registre) : les écritures se font toujours dans l'ordre, en WB.
- **WAR** (lire, puis écrire le même registre) : la lecture en ID se fait toujours avant l'écriture en WB de l'instruction suivante.
- **Hazards de contrôle** (branchements) et **load-use** : ces instructions n'existent pas encore dans ce coeur.

Le test `RV32I_HazardDemo` montre ce comportement avec le programme `BinaryFile_hazards`.

### 3. Quels sont les cas limites typiques à tester ?

Tous ces cas sont dans `BinaryFile_pipelined` et dans le testbench, sauf le premier point (RAW trop proches), qui est dans `BinaryFile_hazards`.

- **Dépendances** : RAW à distance 1, 2, 3 et 4, sur `rs1` et sur `rs2`, plusieurs dépendances de suite, WAW et WAR.
- **Registre x0** : une écriture dans `x0` ne doit rien changer.
- **Même registre** comme source et destination (`ADD x17, x17, x17`), et dernier registre `x31`.
- **Dépassement** : `0xFFFFFFFF + 1 = 0`, `0 - 1 = 0xFFFFFFFF`, `0x7FFFFFFF + 1 = 0x80000000`.
- **Signé et non signé** : `SLT` et `SLTU` avec un nombre négatif, `SRA` et `SRL` avec le bit 31 à 1.
- **Immédiats** : négatifs (extension de signe), -2048 et 2047. `SLTIU` étend aussi le signe avant de comparer.
- **Décalages** : de 0, de 31, et par un registre plus grand que 31 (seuls les 5 bits de poids faible comptent).
- **Instructions invalides** : `exception = 1` au bon cycle, aucun registre modifié, puis le coeur continue normalement.

## Task 3.4 Résolution des hazards

![Schéma du pipeline](schema_pipeline.png)

En noir : le coeur réalisé. En rouge et en bleu : ce qu'il faut ajouter.

**1. Forwarding (rouge).** Le résultat de l'ALU existe déjà dans l'EX-Barrier ou la MEM-Barrier, avant d'être écrit dans le banc de registres. On ajoute un multiplexeur devant chaque entrée de l'ALU pour prendre cette valeur directement. La Forwarding Unit les commande :

```
si      wrEn_MEM et rd_MEM != 0 et rd_MEM == rs1_EX  -> operandA = résultat de MEM
sinon si wrEn_WB et rd_WB  != 0 et rd_WB  == rs1_EX  -> operandA = résultat de WB
sinon                                                -> operandA = valeur lue en ID
```

C'est la même chose pour `rs2` et `operandB`. MEM est prioritaire, car sa valeur est plus récente que celle de WB. `rd = 0` est exclu, car `x0` vaut toujours 0.

L'ID-Barrier doit donc aussi transporter les numéros `rs1` et `rs2`. Pour une instruction de type I, `operandB` est un immédiat : il ne faut pas le remplacer, donc on met `rs2 = 0` dans la barrière.

**2. Banc de registres (rouge).** Le forwarding règle les distances 1 et 2. Pour la distance 3, la lecture et l'écriture du même registre arrivent dans le même cycle : le banc de registres doit alors donner directement la nouvelle valeur.

**3. Hazard Detection Unit (bleu).** Avec seulement les types R et I, les points 1 et 2 suffisent et il ne faut jamais attendre. Si on ajoute `LW` plus tard, la donnée n'existe qu'à la fin de MEM. Si l'instruction suivante en a besoin, il faut bloquer le PC et la IF-Barrier pendant 1 cycle et envoyer une bulle (NOP) dans EX.
