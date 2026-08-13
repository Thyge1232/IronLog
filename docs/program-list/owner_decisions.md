# Ejerbeslutninger — program-list

Log, ikke spec. Beslutningerne er truffet af ejeren 2026-08-12 efter fase 1.

## LST-02 — primærhandlingens placering: ACCEPTERET SOM DEN ER

- **Konflikt:** CONTINUE ligger 641dp fra et naturligt tommelfinger-drejepunkt, Create Program 101dp.
  Skærmens hyppigste handling er 6,3 gange længere væk end dens sjældneste.
- **Ejerens valg:** ingen ændring. Programlisten er en administrationsskærm; LOG-fanen er den
  normale indgang til dagens træning, så afstanden er en konsekvens af listeformen.
- **Fravalgt:** bundforankret Continue-linje (ville give skærmen to solide primary-flader og æde
  72dp af listen ved hvert besøg), og at flytte ACTIVE nederst (bryder læseretning og Von
  Restorff, og kræver scroll for at se det vigtigste).
- **Konsekvens:** ID'et er lukket, ikke parkeret. Findes det igen i en senere audit, er det
  allerede besvaret her.

## LST-03 — rækkens affordance: "EDIT" ØVERST I ⋮-MENUEN

- **Konflikt:** rækkens eget klik åbner builderen, men har ingen synlig affordance og intet navn;
  menuen tilbød Rename og Delete, men ikke Edit.
- **Ejerens valg:** "Edit" bliver menuens øverste punkt, over Rename, i den konstruktive gruppe.
- **Fravalgt:** et chevron på rækken. Det ville give en fjerde glyf i en række der allerede har
  Activate og ⋮ — og chevronen er ikke selv et trykmål, hvilket allerede forvirrer på builderens
  dagsrækker (BLD-01's naboproblem).
- **Konsekvens:** rækkeklikket bliver en genvej frem for den eneste vej. P-12 fjernede menuens
  Activate for at undgå ren redundans; Edit er ikke redundant, fordi der ikke findes en anden
  navngiven vej til builderen.

## LST-05 — sortering af INACTIVE: EFTER SENEST TRÆNET

- **Konflikt:** listen sorteres alfabetisk, mens recency vises på rækkerne uden at påvirke
  rækkefølgen.
- **Ejerens valg:** sortér efter senest trænet.
- **Fravalgt:** alfabetisk (stabil position, men siger intet om hvad der er i brug), og
  to-gruppe-modellen med aldrig-trænede nederst.
- **Åbent implementeringsspørgsmål:** fem af de seks inaktive programmer har ingen
  `lastTrainedDate`. De skal stadig sorteres på noget indbyrdes. Builderen vælger alfabetisk
  inden for gruppen uden historik og lægger dem efter dem med historik — det er den eneste
  rækkefølge der er stabil, og den følger ejerens intention om at det brugte kommer først.
  Noteres her frem for at blive besluttet i stilhed.
- **Konsekvens:** rækkefølgen kan nu ændre sig mellem to besøg. Det er prisen ejeren har valgt.
