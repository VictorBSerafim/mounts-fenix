# Mounts Fenix

[![Switch to English](https://img.shields.io/badge/English-30363d?style=for-the-badge)](README.md)
[![Português](https://img.shields.io/badge/Portugu%C3%AAs-1f6feb?style=for-the-badge)](README.pt-BR.md)

Um plugin para Paper 1.21.4 que faz as montarias boiarem, acrescenta cinco selas míticas, duas armaduras de cavalo e quatro bônus raros de armadura, mostra a ficha de cada animal e permite treiná-los até que atendam a uma trombeta.

Nada aqui deixa uma montaria mais rápida. Uma montaria rápida demais obriga o servidor a carregar terreno sem parar.

As ideias vêm dos data packs [Horses can Float](https://modrinth.com/datapack/horses-can-float), [Mythic Mounts](https://modrinth.com/datapack/mythic_mounts) e [Horses Genetic](https://modrinth.com/datapack/horses-genetic). Este plugin foi escrito do zero e não contém código, textos nem texturas deles.

## Nado

Cavalo, burro, mula, camelo e cavalo zumbi boiam enquanto há um jogador montado, com ou sem sela. Quem cai em água funda não é mais derrubado da montaria, e agachar continua servindo para descer. O nado é lento como no jogo normal.

O cavalo esqueleto continua como no jogo normal: afunda e anda no fundo com o jogador.

## Selas míticas

São raras e aparecem em baús de estruturas, além do saque normal. O bônus vale só enquanto a sela está no animal.

| Sela | Bônus | Onde |
|---|---|---|
| Vigor | 5 corações a mais | Masmorras, fortalezas, mansões da floresta, cofres das câmaras de provação |
| Pena | Pula 30% mais alto e sofre metade do dano de queda | Postos de saqueadores, cidades do End, templos da selva e do deserto |
| Brasa | Imune a fogo e boia na lava, mas quem monta se queima | Fortalezas do Nether, bastiões, portais em ruínas |
| Gelo | A água congela sob a montaria, e o gelo derrete depois de 4 segundos | Naufrágios, ruínas oceânicas grandes, tesouros enterrados |
| Neve | Anda sobre neve fofa | Iglus, casas de vila nevada, caixas de gelo das cidades ancestrais |

- Baús de data packs com tabelas de saque próprias têm 1% de chance de trazer uma das cinco.
- Uma montaria que está boiando com a sela do Gelo salta para fora da água e cai sobre o gelo. Depois de uma queda longa o gelo espera, para a montaria cair na água. Essa sela não faz nada no cavalo esqueleto.
- Com a sela da Brasa, qualquer montaria boia na lava enquanto há um jogador montado, até o cavalo esqueleto, e sobe na margem. Ela anda devagar, como tudo anda na lava no jogo. Quem monta encosta na lava: beba antes uma poção de resistência ao fogo.
- No camelo, a sela da Pena só reduz o dano de queda: uma investida mais forte também seria mais longa.
- As selas têm a aparência de uma sela comum encantada. Elas não precisam de texturas.

## Armaduras de cavalo

As duas são feitas na mesa de ferraria. O nome e os encantamentos da peça continuam.

| Armadura | Molde | Peça | Barra |
|---|---|---|---|
| Netherite | Melhoria de netherite | Armadura de diamante para cavalo | Barra de netherite |
| Enderite | Melhoria de Enderite | Armadura de netherite para cavalo | Barra de Enderite |

| | Armadura | Resistência | Resistência a empurrão |
|---|---|---|---|
| Diamante (para comparar) | 11 | 2 | 0% |
| Netherite | 13 | 3 | 10% |
| Enderite | 15 | 4 | 15% |

- Se caírem na lava como item, nenhuma das duas queima.
- A de Enderite também salva o cavalo do vazio, junto com quem estiver montado, uma vez a cada 20 minutos. Eles voltam ao último chão seguro onde o cavalo foi montado com a armadura, na mesma dimensão.
- A de Enderite precisa do [Gear Fenix](https://github.com/VictorBSerafim/enderite-fenix), o plugin que adiciona a Enderite.
- Como no jogo, só o cavalo usa armadura.
- O servidor oferece um pacote de texturas pequeno a cada jogador que entra. **Para quem recusar, a armadura fica invisível no cavalo**, e o ícone é o da de diamante. A proteção é a mesma.

### Bônus raros

Quatro moldes raros aparecem em baús de estruturas, além do saque normal. Na mesa de ferraria, cada um põe seu bônus em qualquer armadura de cavalo, do couro à Enderite.

| Molde | Material | O que faz | Baús (chance) |
|---|---|---|---|
| Espinhos | Fragmento de prismarinho | Metade do dano de um golpe de perto volta para quem bateu | Templo da selva (6%), ruína submersa grande (3%), cofre da câmara de provação (2%) |
| Muralha | Obsidiana | Metade do dano de projéteis e explosões | Posto de saqueadores (5%), fortaleza do Nether (4%), corredor da fortaleza do End (3%) |
| Guardiã | Maçã dourada | O cavalo recebe 30% do dano de golpes e explosões em quem está montado, e para antes de ficar com menos de 4 corações | Mansão da floresta (6%), tesouro enterrado (4%), pirâmide do deserto (3%) |
| Última Chance | Totem da imortalidade | Salva o cavalo da morte uma vez a cada 30 minutos, com 30% da vida, regeneração e resistência ao fogo por 10 segundos | Tesouro do bastião (6%), cidade ancestral (3%), cidade do End (3%) |

- Com o pacote de texturas, cada molde tem o próprio desenho. Quem recusar vê um molde de acabamento do jogo.
- Cada armadura guarda um bônus. Outro molde troca o que ela tinha.
- O bônus continua quando a armadura vira netherite ou Enderite.
- A Última Chance não funciona no vazio. A espera é do cavalo, então trocar de armadura não a pula.
- Baús de data packs com tabelas de saque próprias têm 0,5% de chance de trazer um dos quatro.

## Ficha

Clique com o botão direito em uma montaria, com papel comum na mão, para ver no chat a vida, a velocidade, a altura do pulo, o treino e a sela. O papel não é gasto.

## Treino

Cavalos, burros, mulas domados e camelos vão até o nível 50 e guardam o que aprenderam. Estes bônus crescem a cada nível, até:

- 30% a mais de vida e um pulo 15% mais alto, que somam com as selas. O camelo não ganha o pulo.
- Cura natural 3 vezes mais rápida.
- 20% menos dano de monstros. Queda, fogo e jogadores machucam como antes.

No nível 50, a montaria também para de empinar ao levar dano, ou seja, não fica mais travada no meio de uma luta, e pode ser vinculada a uma trombeta.

| Atividade | Pontos |
|---|---|
| Cavalgar 100 blocos, com sela e apertando uma tecla de movimento | 10 |
| Um salto bem carregado, no máximo um a cada 3 segundos | 2 |
| Ração de Treino | 100 |

O nível 50 exige 11.800 pontos. Duas rações são feitas com um fardo de feno, uma cenoura dourada, uma maçã e açúcar, em qualquer posição. Os filhotes herdam os valores naturais dos pais, não o treino.

## Trombeta

A trombeta chama uma montaria de qualquer distância, mesmo sem ninguém perto dela. Ela é feita com um chifre de cabra, 4 barras de ouro e uma pérola do End, em qualquer posição, e mantém o som do chifre.

1. Clique com o botão direito, com a trombeta na mão, na sua montaria de nível 50 para vincular as duas. Cada trombeta chama uma montaria, e você pode vinculá-la de novo a outra.
2. Toque a trombeta. A montaria aparece em chão firme perto de você com tudo o que carrega, inclusive passageiros. Dá para chamar de novo depois de 30 segundos.

- Ela nunca cruza dimensões: você e a montaria precisam estar na mesma.
- Só o jogador que vinculou a trombeta pode usá-la. O camelo não tem dono no jogo, então o dele é quem vincular a primeira trombeta.
- A montaria não vem se outro jogador estiver nela ou se não houver um lugar seguro. A trombeta avisa o motivo, sem a espera de 30 segundos.
- Se a montaria morrer, a trombeta avisa e fica livre para outra.

## Bom saber

- Dentro de uma região do [vane](https://github.com/oddlama/vane), só quem tem permissão para construir congela a água. O vane é opcional.
- Chances, baús, bônus, números das armaduras, treino, receitas e texturas ficam em `plugins/MountsFenix/config.yml`. Reinicie o servidor depois de mudar.
- `/montarias <vigor|pena|brasa|gelo|neve|armadura-netherite|armadura-enderite|molde-espinhos|molde-muralha|molde-guardia|molde-ultima-chance|racao|trombeta> [jogador]` entrega um item. Exige a permissão `mountsfenix.admin`, que os operadores têm.
- Os textos do jogo são em português do Brasil.
- Se você remover o plugin, os bônus que já estão em um animal ficam nele. Tire as selas míticas antes.

## Instalação

1. Faça backup do mundo.
2. Coloque [`mounts-fenix-1.1.0.jar`](dist/mounts-fenix-1.1.0.jar) na pasta `plugins` do servidor.
3. Reinicie o servidor.

## Compilação

Você precisa do JDK 21, da pasta de um servidor Paper 1.21.4 (build 232) que já foi iniciado uma vez e de uma pasta com `vane-core` e `vane-regions` 1.17.3.

```sh
./build.sh /caminho/do/jdk-21/bin /caminho/do/servidor /caminho/dos/jars-do-vane
```

Depois de mudar algo em `resource-pack/`, rode `./textures.sh /caminho/do/jdk-21/bin` antes de compilar. Ele gera o zip de texturas em `dist` e escreve o sha1 dele na configuração.

## Situação dos testes

A versão 1.0.0 foi testada em um servidor Paper 1.21.4 com jogadores simulados e montarias que se movem com a física do próprio jogo. Ela também foi jogada com um cliente real do Minecraft em um servidor de teste local, onde o nado, as armaduras de cavalo com as texturas e o resgate do vazio funcionaram bem. Os quatro bônus raros da 1.1.0 e os moldes deles também foram experimentados lá com um cliente real.

- Coberto: boiar na água e na lava e subir na margem com cada tipo de montaria, o cavalo esqueleto no fundo, cada sela posta e tirada, morte, reinício do servidor, chunks descarregados, saque dos baús, treino, ficha, regiões do vane, as armaduras de cavalo (ferraria, proteção, lava e queda no vazio, com e sem jogador), os bônus raros (ferraria, saque e cada efeito) e a trombeta (chunks descarregados, longas distâncias, outra dimensão, reinício e queda do servidor logo após um chamado).
- Com ping muito alto (500 ms), o cavalo ainda balança um pouco ao boiar, e o gelo pode aparecer com um leve atraso na frente dos cavalos mais rápidos.
- Custo com 10 jogadores montados em um PC comum, a cada tick de 50 ms: 0,06 a 0,11 ms em terra, 0,10 ms boiando e 0,50 ms com os dez correndo sobre a água com a sela do Gelo. Sem ninguém montado, nenhuma tarefa roda.

## Licença

[MIT](LICENSE), menos as texturas: as armaduras são a de diamante para cavalo do jogo com outras cores, e os moldes têm a forma e as sombras dos moldes de acabamento do jogo. Os originais pertencem à Mojang.
