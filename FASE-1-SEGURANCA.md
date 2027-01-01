# E.xess 1.0.4 — Segurança do mundo

## Comportamento

Os eventos, entidades, constantes de progressão e recursos visuais foram mantidos.
Alterações de blocos passam por `WorldSafety` antes da escrita.

- Entidades e Rainha preservam entidades de bloco, blocos de outros namespaces e
  posições registradas como colocadas por jogadores. A destruição comum fica
  limitada a uma lista conservadora de terreno natural.
- A Rainha ainda transforma terreno e árvores naturais quando a vizinhança
  passa pela verificação.
- A escavação verifica a área antes de iniciar e revalida cada alteração.
- Estruturas e marcadores verificam a área e os blocos antes de escrever.
- O evento de cama e fogo continua disponível em locais isolados. Camas de
  construções detectadas são preservadas. A cama isolada é uma exceção
  intencional à proteção de blocos colocados por jogadores.
- São respeitados os limites do mundo e a região de spawn configurada no
  Overworld, inclusive para operadores. Uma distância de proteção zero desativa
  essa verificação de spawn.

## Proteções de terceiros

O mod consulta `ForgeHooks.canEntityDestroy` para alterações feitas por
entidades e publica uma sondagem `BlockEvent.BreakEvent` com o jogador falso
`[E.xess]` para cada alteração proposta, inclusive colocação em ar. O evento
é apenas uma consulta, sem quebra de jogador, coleta ou geração de itens.
Mods que ignoram jogadores falsos ou não verificam esse evento podem não
proteger suas regiões. Outros ouvintes podem registrar as sondagens ou reagir
a elas. Teste com o mod de claims usado no servidor.

Para integração explícita, um mod pode assinar
`com.exess.mod.world.WorldChangeEvent` no `MinecraftForge.EVENT_BUS` e
cancelá-lo. O evento informa dimensão, limites inclusivos, causa, ator opcional
e bloco de destino. Quando `isArea()` é verdadeiro, a operação é uma consulta
de área e o bloco de destino é nulo. Consultas por bloco também são emitidas.
O veto de área evita iniciar operações em massa.

## Limitações

- O registro de posições colocadas começa quando esta versão está instalada.
  Construções antigas feitas somente de blocos naturais podem ser
  indistinguíveis do terreno. Colocações diretas de outros mods também podem
  não emitir eventos de colocação.
- O fogo é validado no momento da ignição. A propagação posterior segue as
  regras do Minecraft e pode alcançar áreas fora da região examinada.
- A proteção de regiões de terceiros depende da integração descrita acima.
- O registro de posições é persistido por dimensão e pode crescer em mundos
  com muitas colocações. Operações em massa e sondagens de permissões têm custo
  adicional de processamento.

## Validação no Forge 1.20.1

Compile com Java 17 e Gradle 8.1.1 usando `gradle build`. O workflow existente
também executa esse comando. Faça os testes em uma cópia do mundo.

1. Coloque um baú, uma máquina de outro mod e blocos de pedra em uma casa.
   Invoque a Torre e a Rainha com os comandos existentes. Confira os blocos.
2. Ative `/exess gato` e observe eventos em áreas abertas e construídas.
   Confira que a escavação e o fogo não iniciam perto da casa detectada.
3. Na dimensão Levy Evil, construa uma base no caminho de uma estrutura.
   Confira que a estrutura não a sobrescreve.
4. Repita em uma região protegida pelo mod de claims do servidor e com
   `mobGriefing` desativado. Verifique também as permissões de jogadores falsos.
5. Salve e recarregue o mundo e repita os testes de blocos colocados.
