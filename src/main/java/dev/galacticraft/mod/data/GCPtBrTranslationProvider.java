/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.data;

import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.world.biome.GCBiomes;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.concurrent.CompletableFuture;

/**
 * Brazilian Portuguese ({@code pt_br}) translations for Phase 4 outer moons,
 * blocks, biomes, and Aerospace Manual entries (all 11 moons, Asteroid Taxonomy,
 * and Gas Giant Aerostatic Engineering).
 */
public class GCPtBrTranslationProvider extends FabricLanguageProvider {
    public GCPtBrTranslationProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, "pt_br", registriesFuture);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
        // Outer Moon Blocks
        builder.add(GCBlocks.TITAN_THOLIN_SAND, "Areia de Tolina de Titã");
        builder.add(GCBlocks.TITAN_HYDROCARBON_CRUST, "Crosta de Hidrocarbonetos de Titã");
        builder.add(GCBlocks.TITAN_WATER_ICE_ROCK, "Rocha de Gelo de Água de Titã");
        builder.add(GCBlocks.TITAN_MAGNESIUM_ORE, "Minério de Magnésio de Titã");
        builder.add(GCBlocks.TITAN_IRON_ORE, "Minério de Ferro de Titã");
        builder.add(GCBlocks.TITAN_SILICON_ORE, "Minério de Silício de Titã");

        builder.add(GCBlocks.ENCELADUS_ICE_CRUST, "Crosta de Gelo de Encélado");
        builder.add(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE, "Gelo das Listras de Tigre de Encélado");
        builder.add(GCBlocks.ENCELADUS_SEABED_ROCK, "Rocha de Fundo Oceânico de Encélado");
        builder.add(GCBlocks.ENCELADUS_MAGNESIUM_ORE, "Minério de Magnésio de Encélado");
        builder.add(GCBlocks.ENCELADUS_NIOBIUM_ORE, "Minério de Nióbio de Encélado");

        builder.add(GCBlocks.TITANIA_ICE_SILICATE, "Rocha de Gelo-Silicato de Titânia");
        builder.add(GCBlocks.TITANIA_FROST_CRUST, "Crosta Gélida de Titânia");
        builder.add(GCBlocks.TITANIA_CHASM_SLATE, "Ardósia dos Cânions de Titânia");
        builder.add(GCBlocks.TITANIA_URANIUM_ORE, "Minério de Urânio de Titânia");
        builder.add(GCBlocks.TITANIA_LONSDALEITE_ORE, "Minério de Lonsdaleíta de Titânia");
        builder.add(GCBlocks.TITANIA_TITANIUM_ORE, "Minério de Titânio de Titânia");

        builder.add(GCBlocks.OBERON_DARK_ROCK, "Rocha Escura de Oberon");
        builder.add(GCBlocks.OBERON_REDDISH_REGOLITH, "Regolito Avermelhado de Oberon");
        builder.add(GCBlocks.OBERON_IMPACT_BRECCIA, "Brecha de Impacto de Oberon");
        builder.add(GCBlocks.OBERON_URANIUM_ORE, "Minério de Urânio de Oberon");
        builder.add(GCBlocks.OBERON_NIOBIUM_ORE, "Minério de Nióbio de Oberon");

        builder.add(GCBlocks.TRITON_NITROGEN_ICE, "Gelo de Nitrogênio de Tritão");
        builder.add(GCBlocks.TRITON_CANTALOUPE_CRUST, "Crosta Cantaloupe de Tritão");
        builder.add(GCBlocks.TRITON_CRYO_BASALT, "Criobasalto de Tritão");
        builder.add(GCBlocks.TRITON_SUPERIONIC_ORE, "Minério de Gelo Superiônico de Tritão");
        builder.add(GCBlocks.TRITON_XENON_CLATHRATE_ORE, "Minério de Clatrato de Xenônio de Tritão");

        // Celestial Bodies
        builder.add(Translations.CelestialBody.TITAN, "Titã");
        builder.add(Translations.CelestialBody.TITAN_DESC, "A maior lua de Saturno e o único satélite natural do Sistema Solar com atmosfera densa de 1,45 bar (94,2% N2 e 5,65% CH4). Sob névoa laranja de tolinas a -179C, lagos de metano líquido esculpem dunas orgânicas e rocha de gelo.");
        builder.add(Translations.CelestialBody.ENCELADUS, "Encélado");
        builder.add(Translations.CelestialBody.ENCELADUS_DESC, "Lua gelada de alto albedo em Saturno, marcada pelas fissuras criovulcânicas Tiger Stripes que expelem plumas de um oceano hidrotermal subterrâneo.");
        builder.add(Translations.CelestialBody.TITANIA, "Titânia");
        builder.add(Translations.CelestialBody.TITANIA_DESC, "A maior lua de Urano, cortada pelos colossais cânions tectônicos Messina Chasmata ricos em Urânio e Lonsdaleíta hexagonal.");
        builder.add(Translations.CelestialBody.OBERON, "Oberon");
        builder.add(Translations.CelestialBody.OBERON_DESC, "A lua principal mais externa de Urano, com crateras escuras avermelhadas, picos de brecha de impacto e depósitos de Urânio e Nióbio.");
        builder.add(Translations.CelestialBody.TRITON, "Tritão");
        builder.add(Translations.CelestialBody.TRITON_DESC, "Lua retrógrada de Netuno capturada do Cinturão de Kuiper a -235C, com terreno cantaloupe, gêiseres de nitrogênio, Gelo Superiônico e Clatratos de Xenônio.");

        // Biomes
        addBiome(builder, GCBiomes.Titan.METHANE_SEAS, "Mares de Metano Kraken");
        addBiome(builder, GCBiomes.Titan.THOLIN_DUNES, "Dunas Orgânicas de Tolina");
        addBiome(builder, GCBiomes.Titan.ICE_HIGHLANDS, "Terras Altas de Gelo Xanadu");
        addBiome(builder, GCBiomes.Titan.CRYO_CAVERNS, "Criocavernas de Titã");

        addBiome(builder, GCBiomes.Enceladus.SNOW_PLAINS, "Planícies de Neve de Alto Albedo");
        addBiome(builder, GCBiomes.Enceladus.TIGER_STRIPES, "Fendas Criovulcânicas Tiger Stripes");
        addBiome(builder, GCBiomes.Enceladus.CRATERED_RIDGES, "Cristas Geladas com Crateras");
        addBiome(builder, GCBiomes.Enceladus.HYDROTHERMAL_OCEAN, "Oceano Hidrotermal de Encélado");

        addBiome(builder, GCBiomes.Titania.MESSINA_CHASMATA, "Cânions Messina Chasmata");
        addBiome(builder, GCBiomes.Titania.FROST_PLAINS, "Planícies Gélidas de Titânia");
        addBiome(builder, GCBiomes.Titania.SCARP_HIGHLANDS, "Escaras Tectônicas");
        addBiome(builder, GCBiomes.Titania.FAULT_CAVERNS, "Cavernas de Falha Tectônica");

        addBiome(builder, GCBiomes.Oberon.RED_PLAINS, "Planícies Avermelhadas");
        addBiome(builder, GCBiomes.Oberon.IMPACT_PEAKS, "Picos de Impacto de Oberon");
        addBiome(builder, GCBiomes.Oberon.DARK_BASINS, "Bacias Escuras de Carbono");
        addBiome(builder, GCBiomes.Oberon.ANCIENT_CAVERNS, "Cavernas Antigas de Impacto");

        addBiome(builder, GCBiomes.Triton.CANTALOUPE_TERRAIN, "Terreno Cantaloupe");
        addBiome(builder, GCBiomes.Triton.NITROGEN_GEYSERS, "Campos de Gêiseres de Nitrogênio");
        addBiome(builder, GCBiomes.Triton.POLAR_ICE_CAP, "Calota Polar de Nitrogênio");
        addBiome(builder, GCBiomes.Triton.SUPERIONIC_CAVERNS, "Criocavernas Superiônicas");

        // Manual Atlas & Field Guides (All 11 Moons + Asteroid Taxonomy + Gas Giant Aerostatics)
        builder.add("manual.galacticraft.atlas.phobos.title", "Fobos (Lua de Marte)");
        builder.add("manual.galacticraft.atlas.phobos.hazards", "Microgravidade (0,015G), vácuo, Bacia Stickney e sulcos de maré. Ferro Meteórico e Grafite.");
        builder.add("manual.galacticraft.atlas.deimos.title", "Deimos (Lua de Marte)");
        builder.add("manual.galacticraft.atlas.deimos.hazards", "Gravidade ultrabaixa (0,012G), encostas suaves de regolito, vácuo. Silício e Alumínio.");
        builder.add("manual.galacticraft.atlas.io.title", "Io (Lua de Júpiter)");
        builder.add("manual.galacticraft.atlas.io.hazards", "Radiação joviana intensa e vulcanismo de enxofre (0,183G). Principal fonte lunar de Paládio, Enxofre e Titânio.");
        builder.add("manual.galacticraft.atlas.europa.title", "Europa (Lua de Júpiter)");
        builder.add("manual.galacticraft.atlas.europa.hazards", "Crosta de gelo (-220C) sobre oceano subterrâneo global (Y<24). Gelo Denso, Deutério e Nióbio.");
        builder.add("manual.galacticraft.atlas.ganymede.title", "Ganimedes (Lua de Júpiter)");
        builder.add("manual.galacticraft.atlas.ganymede.hazards", "Auroras magnetosféricas e sulcos tectônicos (0,146G). Nióbio, Titânio e Paládio.");
        builder.add("manual.galacticraft.atlas.callisto.title", "Calisto (Lua de Júpiter)");
        builder.add("manual.galacticraft.atlas.callisto.hazards", "Menor cinturão de radiação em Júpiter e anéis de Valhalla. Base segura com Ferro, Alumínio, Nióbio e Gelo.");
        builder.add("manual.galacticraft.atlas.titan.title", "Titã (Lua de Saturno)");
        builder.add("manual.galacticraft.atlas.titan.hazards", "Atmosfera laranja densa de 1,45 bar (-180C), mares de metano líquido e dunas de tolina. Coleta direta de CH4/N2 no Fracionador e Magnésio.");
        builder.add("manual.galacticraft.atlas.enceladus.title", "Encélado (Lua de Saturno)");
        builder.add("manual.galacticraft.atlas.enceladus.hazards", "0,012G, neve brilhante, fissuras Tiger Stripes sobre oceano hidrotermal (Y<20). Gelo Denso, Magnésio e Nióbio.");
        builder.add("manual.galacticraft.atlas.titania.title", "Titânia (Lua de Urano)");
        builder.add("manual.galacticraft.atlas.titania.hazards", "Cânions tectônicos Messina Chasmata (-213C), 0,039G. Principal fonte lunar de Urânio e Lonsdaleíta Hexagonal.");
        builder.add("manual.galacticraft.atlas.oberon.title", "Oberon (Lua de Urano)");
        builder.add("manual.galacticraft.atlas.oberon.hazards", "Planícies escuras avermelhadas e picos de impacto (-203C), 0,035G. Rico em Urânio e Nióbio.");
        builder.add("manual.galacticraft.atlas.triton.title", "Tritão (Lua de Netuno)");
        builder.add("manual.galacticraft.atlas.triton.hazards", "Mundo retrógrado a -238C, terreno cantaloupe e gêiseres de nitrogênio. Gelo Superiônico e Clatratos de Xenônio.");

        builder.add("manual.galacticraft.entry.asteroid_taxonomy.title", "Taxonomia Espectral do Cinturão de Asteroides");
        builder.add("manual.galacticraft.entry.asteroid_taxonomy.h1", "Tipos C, S, M e Lacuna de Kirkwood");
        builder.add("manual.galacticraft.entry.asteroid_taxonomy.body1", "O Cinturão de Asteroides divide-se em quatro biomas espectrais: Tipo C Carbonáceo (rocha escura, grafite, gelo denso), Tipo S Silicato (ferro, alumínio, silício, cobre), Tipo M Metálico (ferro meteórico, ilmenita, nióbio, ouro) e a Lacuna de Ressonância de Kirkwood com micro-detritos e estações abandonadas.");
        builder.add("manual.galacticraft.entry.asteroid_taxonomy.tip1", "Procure asteroides rubble-pile, binários de contato bilobados e fragmentos cometários com bolsões de gelo.");

        builder.add("manual.galacticraft.entry.aerostatic_giants.title", "Engenharia Aerostática nos Gigantes Gasosos");
        builder.add("manual.galacticraft.entry.aerostatic_giants.h1", "Plataformas Flutuantes (Y=180-260) e Núcleos Abissais");
        builder.add("manual.galacticraft.entry.aerostatic_giants.body1", "Júpiter, Saturno, Urano e Netuno não possuem superfície rochosa. Os foguetes montam uma Plataforma Aerostática 7x7 em Y=216 na alta atmosfera segura (0,5-2,5 bar). Descer abaixo de Y=175 eleva exponencialmente a pressão hiperbárica e os ventos zonais; o Fracionador Atmosférico ganha até 2,5x de rendimento em profundidades pressurizadas.");
        builder.add("manual.galacticraft.entry.aerostatic_giants.warn1", "Explorar o Núcleo Abissal esparso (Y=-64..-20) sob 80-200+ bar exige Controlador de Escudo + Revestimento Isotérmico T2 — ou minere os minérios equivalentes nas luas!");

        // Fase 5: Manual Espacial — Veículos Modulares, Caixas Multi-Slot, Aerodinâmica & AI_CORE
        builder.add("manual.galacticraft.entry.vehicles_assembly.title", "Veículos Elétricos Modulares");
        builder.add("manual.galacticraft.entry.vehicles_assembly.h1", "Montagem Física Peça por Peça");
        builder.add("manual.galacticraft.entry.vehicles_assembly.body1", "Todos os veículos planetários do Galacticraft 5 são 100% elétricos e montados fisicamente no mundo. Fabrique chassis e módulos nas 4 Bancadas NASA 2x1 (Chassis, Propulsão Elétrica, Rodas/Locomoção e Aviônicos/Acessórios), posicione o chassi no solo e encaixe cada roda, rotor, asa, motor, bateria, assento e mostrador diretamente no seu hardpoint 3D.");
        builder.add("manual.galacticraft.entry.vehicles_assembly.tip1", "Pressione [P] sentado (ou Shift+Clique Direito no casco) para abrir o Painel do Cockpit sem blur. Mire diretamente na peça instalada com a Chave de Montagem para remover apenas aquela peça exata.");
        builder.add("manual.galacticraft.entry.vehicles_assembly.flow_title", "Fluxo de Montagem em 4 Etapas");
        builder.add("manual.galacticraft.flow.vehicle.s1", "1. Fabrique e Posicione o Chassi");
        builder.add("manual.galacticraft.flow.vehicle.d1", "Construa um Apollo LRV, NASA SEV Pressurizado, Mars 6x6, Helicóptero, VTOL ou Avião.");
        builder.add("manual.galacticraft.flow.vehicle.s2", "2. Acople Rodas ou Superfícies de Voo");
        builder.add("manual.galacticraft.flow.vehicle.d2", "Instale rodas cubo a cubo, ou rotores, asas, hélices e trem de pouso retrátil.");
        builder.add("manual.galacticraft.flow.vehicle.s3", "3. Instale Motor Elétrico e Energia");
        builder.add("manual.galacticraft.flow.vehicle.d3", "Todo veículo exige um Motor de Tração Elétrico mais Banco de Baterias, Painel Solar ou RTG.");
        builder.add("manual.galacticraft.flow.vehicle.s4", "4. Assentos, Mostradores e Cabine");
        builder.add("manual.galacticraft.flow.vehicle.d4", "Encaixe mostradores analógicos no painel; cabines pressurizadas (SEV, 6x6, aeronaves) protegem sem gastar O2 do traje.");
        builder.add("manual.galacticraft.entry.vehicles_assembly.flow_cap", "Mire nas portas ou rampa traseira com a mão vazia + Shift+Clique Direito para abrir/fechar no mundo.");
        builder.add("manual.galacticraft.entry.vehicles_assembly.craft_bench", "Bancada de Montagem de Chassis");
        builder.add("manual.galacticraft.entry.vehicles_assembly.craft_bench_cap", "Prancheta técnica NASA 2x1 para fabricar chassis de veículos.");
        builder.add("manual.galacticraft.entry.vehicles_assembly.craft_wrench", "Chave de Montagem de Veículos");
        builder.add("manual.galacticraft.entry.vehicles_assembly.craft_wrench_cap", "Destaca hardpoints 3D exatos, desacopla peças e empacota veículos em Caixas de Carga.");

        builder.add("manual.galacticraft.entry.vehicles_crates.title", "Caixas de Veículos no Foguete");
        builder.add("manual.galacticraft.entry.vehicles_crates.h1", "Grade de Carga 2D Multi-Slot");
        builder.add("manual.galacticraft.entry.vehicles_crates.body1", "Faça Shift+Clique Direito no casco de qualquer veículo com a Chave de Montagem para empacotá-lo em uma Caixa de Transporte portátil. Todas as peças, energia, configuração de IA e carga ficam preservados em DataComponents. Carregue a caixa na grade 2D do foguete para levar veículos a qualquer planeta ou lua!");
        builder.add("manual.galacticraft.entry.vehicles_crates.info1", "Tamanho na Grade do Foguete: SMALL (Apollo LRV, Micro-Drone) = 2x2 slots | MEDIUM (NASA SEV, Helicóptero Leve, Avião Leve) = 3x2 slots | LARGE (Mars 6x6, VTOL Pesado, Avião de Carga) = 4x3 slots.");

        builder.add("manual.galacticraft.entry.vehicles_aero.title", "Aerodinâmica Planetária e VTOL");
        builder.add("manual.galacticraft.entry.vehicles_aero.h1", "Gravidade, Atmosfera e Propulsão no Vácuo");
        builder.add("manual.galacticraft.entry.vehicles_aero.body1", "A física dos veículos responde à gravidade e pressão reais de cada planeta. A tração terrestre escala com raiz(g), erguendo arcos balísticos de regolito lunar (0,166G). O empuxo de rotores segue T ~ (P * R^2 * rho)^(1/3): Terra e Titã suportam Rotores Pesados, Marte rarefeito (0,006 atm) exige Rotores Coaxiais de Alta RPM e mundos sem ar (Lua, Asteroides, Mercúrio) exigem Propulsores VTOL Elétricos.");
        builder.add("manual.galacticraft.entry.vehicles_aero.warn1", "Rotores aerodinâmicos e aviões não geram sustentação no vácuo (pressão < 0,005 atm)! Instale Propulsores VTOL Elétricos em rotorcraft ou nos pods híbridos das asas antes de voar em luas sem atmosfera.");
        builder.add("manual.galacticraft.entry.vehicles_aero.h2", "Asa Fixa, Estol e Drone FPV");
        builder.add("manual.galacticraft.entry.vehicles_aero.body2", "Aviões calculam sustentação L = 0,5 * rho * V^2 * S * CL e velocidade de estol V_stall. Controle o Throttle com as setas Cima/Baixo, recolha o trem de pouso após decolar e use Asas de Alto Alongamento em Marte. Micro-Drones também podem ser pilotados à distância em 1ª pessoa (FPV) com o Controle Remoto de Drone.");
        builder.add("manual.galacticraft.entry.vehicles_aero.tip2", "Dica: Em atmosferas densas (Terra, Titã, Vênus), voos rápidos formam trilhas de condensação nas pontas das asas e vórtices de poeira atrás das hélices.");

        builder.add("manual.galacticraft.entry.vehicles_ai.title", "Programação do Núcleo AI_CORE");
        builder.add("manual.galacticraft.entry.vehicles_ai.h1", "Autonomia 2.5D e 3D Autoritativa no Servidor");
        builder.add("manual.galacticraft.entry.vehicles_ai.body1", "Instale um Módulo Núcleo de IA no slot ai_core_slot de qualquer veículo e abra o Terminal de Missão IA pelo Painel do Cockpit. Rovers terrestres usam mapa de custo 2.5D estilo NASA JPL ENav com sensor de borda de cratera, desvio de outros veículos e recuperação de atolamento. Helicópteros e aviões executam decolagem, cruzeiro 3D, aproximação em rampa e arremetida automática.");
        builder.add("manual.galacticraft.entry.vehicles_ai.tip1", "Quando a bateria cai abaixo de 20% ou o compartimento de carga enche, veículos autônomos entram em RETURN_TO_BASE para recarregar na base e liberam os chunk tickets com segurança.");
        builder.add("manual.galacticraft.entry.vehicles_ai.flow_title", "4 Papéis de Missão Autônoma");
        builder.add("manual.galacticraft.flow.ai.s1", "1. Explorador Científico");
        builder.add("manual.galacticraft.flow.ai.d1", "Patrulha waypoints, executa escaneamento a laser e perfuração geológica, coletando amostras.");
        builder.add("manual.galacticraft.flow.ai.s2", "2. Transporte de Carga");
        builder.add("manual.galacticraft.flow.ai.d2", "Transporta itens entre pads de Origem e Destino, baixando rampas e transferindo via Fabric Transfer API.");
        builder.add("manual.galacticraft.flow.ai.s3", "3. Táxi de Passageiros");
        builder.add("manual.galacticraft.flow.ai.d3", "Transporta Jogadores e Aldeões Lunares com segurança mantendo a navegação autônoma ativa.");
        builder.add("manual.galacticraft.flow.ai.s4", "4. Escolta e Patrulha");
        builder.add("manual.galacticraft.flow.ai.d4", "Acompanha o proprietário em comboio terrestre ou escolta aérea de drone/helicóptero.");
        builder.add("manual.galacticraft.entry.vehicles_ai.flow_cap", "Você pode alternar entre Modo Autônomo e Modo Manual a qualquer momento pelo Painel do Cockpit.");

        builder.add("block.galacticraft.cargo_loader", "Carregador de Carga");
        builder.add("block.galacticraft.cargo_unloader", "Descarregador de Carga");
        builder.add("block.galacticraft.launch_controller", "Controlador de Lançamento");
        builder.add("block.galacticraft.landing_pad_terminal", "Terminal de Plataforma de Pouso");
        builder.add("block.galacticraft.vehicle_pad_terminal", "Terminal de Plataforma de Veículos");
        builder.add("block.galacticraft.launch_controller.description", "Automatiza lançamentos não-tripulados entre plataformas vinculadas por frequência com carregamento seguro de chunks.");
        builder.add("block.galacticraft.landing_pad_terminal.description", "Forma uma plataforma de pouso plana independente do hangar de montagem, com nome personalizado, carga, combustível e relançamento.");
        builder.add("block.galacticraft.vehicle_pad_terminal.description", "Forma uma plataforma automatizada 3x3 ou 5x5 de serviço e recarga de veículos que carrega TRE, descarrega carga e repara veículos e Astro Miners até 100%.");
        builder.add("ui.galacticraft.status.loading_cargo", "Carregando Carga");
        builder.add("ui.galacticraft.status.unloading_cargo", "Descarregando Carga");
        builder.add("ui.galacticraft.status.no_items", "Sem Itens");
        builder.add("ui.galacticraft.status.inventory_full", "Inventário Cheio");
        builder.add("ui.galacticraft.status.rocket_empty", "Foguete Vazio");
        builder.add("ui.galacticraft.status.launch_controller_ready", "Pronto");
        builder.add("ui.galacticraft.status.launch_controller_launching", "Lançando");
        builder.add("ui.galacticraft.status.no_launch_pad", "Sem Plataforma");
        builder.add("ui.galacticraft.status.frequency_conflict", "Conflito de Frequência");
        builder.add("ui.galacticraft.status.invalid_destination", "Destino Inválido");
        builder.add("ui.galacticraft.launch_controller.local_freq", "Loc:");
        builder.add("ui.galacticraft.launch_controller.dest_freq", "Dst:");
        builder.add("ui.galacticraft.launch_controller.auto_launch", "Auto: %s");
        builder.add("ui.galacticraft.launch_controller.chunk_load", "Chunk: %s");
        builder.add("ui.galacticraft.launch_controller.launch_now", "LANÇAR");
        builder.add("ui.galacticraft.launch_controller.freq_conflict", "CONFLITO FREQ");
        builder.add("ui.galacticraft.launch_controller.dest_ok", "DEST #%s OK");
        builder.add("ui.galacticraft.launch_controller.dest_missing", "SEM DEST #%s");
        builder.add("ui.galacticraft.launch_controller.orbit_hold", "DEFINA DESTINO");
        builder.add("ui.galacticraft.launch_controller.mode.instant", "Instantâneo");
        builder.add("ui.galacticraft.launch_controller.mode.cargo_unloaded", "Carga Vazia");
        builder.add("ui.galacticraft.launch_controller.mode.cargo_full", "Carga Cheia");
        builder.add("ui.galacticraft.launch_controller.mode.rocket_fueled", "Tanque Cheio");
        builder.add("ui.galacticraft.launch_controller.mode.ten_second_delay", "Atraso 10s");
        builder.add("ui.galacticraft.launch_controller.mode.thirty_second_delay", "Atraso 30s");
        builder.add("ui.galacticraft.launch_controller.mode.one_minute_delay", "Atraso 1 min");
        builder.add("ui.galacticraft.launch_controller.mode.five_minute_delay", "Atraso 5 min");
        builder.add("ui.galacticraft.launch_controller.mode.custom_delay", "Timer: %s");
        builder.add("ui.galacticraft.launch_controller.mode.redstone_signal", "Sinal Redstone");
        builder.add("ui.galacticraft.landing_pad.name", "Nome:");
        builder.add("ui.galacticraft.landing_pad.form", "Formar Pad");
        builder.add("ui.galacticraft.landing_pad.disassemble", "Desvincular");
        builder.add("ui.galacticraft.landing_pad.waiting", "Pad de pouso pronto — aguardando foguete");
        builder.add("ui.galacticraft.landing_pad.unformed_hint", "Escolha o tamanho e clique em Formar Pad");
        builder.add(Translations.Ui.UPGRADE_PCB_TITLE, "Upgrades");
        builder.add(Translations.Ui.UPGRADE_BAY_SPEED, "Velocidade");
        builder.add(Translations.Ui.UPGRADE_BAY_EFFICIENCY, "Eficiência");
        builder.add(Translations.Ui.UPGRADE_BAY_CAPACITY, "Capacidade");
        builder.add(Translations.Ui.UPGRADE_BAY_STABILIZER, "Estabilizador");
        builder.add(Translations.Ui.UPGRADE_BAY_EMPTY, "Soquete ZIF de Expansão (Vazio)");
        builder.add(Translations.Ui.OUTPUT_LABEL, "SAÍDA");
        builder.add(Translations.Ui.SOLAR_TRACKER_MPPT, "MPPT");
        builder.add(Translations.Ui.SOLAR_TRACKER_FIXED, "FIXO");
        builder.add(Translations.Ui.REFINERY_REFINING, "REFINANDO");
        builder.add(Translations.Ui.REFINERY_IDLE, "OCIOSO");

        builder.add("manual.galacticraft.entry.launch_logistics.title", "Logística Interplanetária e Lançamento Automático");
        builder.add("manual.galacticraft.entry.launch_logistics.h1", "Voos Autônomos Pad-a-Pad de Carga");
        builder.add("manual.galacticraft.entry.launch_logistics.body1", "Instale um Controlador de Lançamento ao lado de um Terminal do Hangar formado junto com Carregador de Carga, Descarregador de Carga e Carregador de Combustível. Defina uma Frequência Local única para cada plataforma e configure a Frequência de Destino (inclusive entre planetas e luas diferentes). Ative Auto-Launch e escolha entre 7 modos: Instantâneo, Carga Vazia, Carga Cheia, Tanque Cheio, Atraso 10s, Atraso 30s ou Sinal Redstone.");
        builder.add("manual.galacticraft.entry.launch_logistics.tip1", "Ative o Carregamento de Chunks (Chunk: ON) em Controladores energizados para manter plataformas remotas ativas com segurança. Se o pad de destino estiver ocupado ou destruído durante o voo, o foguete retorna automaticamente à origem sem perder a carga.");
        builder.add("manual.galacticraft.entry.launch_logistics.flow_title", "Ciclo Automatizado de Suprimentos");
        builder.add("manual.galacticraft.flow.launch.s1", "1. Carga e Combustível");
        builder.add("manual.galacticraft.flow.launch.d1", "Carregador de Carga e Carregador de Combustível abastecem o foguete modular atracado no pad.");
        builder.add("manual.galacticraft.flow.launch.s2", "2. Disparo por Frequência");
        builder.add("manual.galacticraft.flow.launch.d2", "O Controlador de Lançamento detecta o gatilho configurado e inicia a decolagem não-tripulada para o destino.");
        builder.add("manual.galacticraft.flow.launch.s3", "3. Transferência Orbital");
        builder.add("manual.galacticraft.flow.launch.d3", "Em Y >= 1200 o foguete consulta o índice global de frequências, troca de dimensão e pousa propulsivamente no pad alvo.");
        builder.add("manual.galacticraft.flow.launch.s4", "4. Descarga e Retorno");
        builder.add("manual.galacticraft.flow.launch.d4", "O Descarregador de Carga esvazia o foguete na base; configure o controlador de destino para Carga Vazia para enviá-lo de volta!");
        builder.add("manual.galacticraft.entry.launch_logistics.flow_cap", "As frequências são globais entre todas as dimensões e são liberadas automaticamente ao quebrar o Controlador.");

        builder.add("subtitles.galacticraft.entity.vehicle.electric_motor", "Motor elétrico de veículo zune");
        builder.add("subtitles.galacticraft.entity.vehicle.rotor_blades", "Pás de rotor giram");
        builder.add("subtitles.galacticraft.entity.vehicle.propeller", "Hélice elétrica gira");
        builder.add("subtitles.galacticraft.entity.vehicle.vtol_thruster", "Propulsor VTOL elétrico dispara");
        builder.add("subtitles.galacticraft.entity.vehicle.gear_hydraulics", "Hidráulica do trem de pouso atua");

        builder.add("block.galacticraft.vehicle_part_fabricator", "Fabricador Universal de Veículos");
        builder.add("block.galacticraft.chassis_bench", "Bancada de Montagem de Chassis");
        builder.add("block.galacticraft.electric_motor_bench", "Bancada de Propulsão Elétrica");
        builder.add("block.galacticraft.wheel_locomotion_bench", "Bancada de Rodas e Suspensão");
        builder.add("block.galacticraft.vehicle_accessories_bench", "Bancada de Aviônicos e Acessórios");
        builder.add("gui.galacticraft.vehicle_bench.category.chassis", "CHASSIS");
        builder.add("gui.galacticraft.vehicle_bench.category.powerplant", "ELÉTRICO");
        builder.add("gui.galacticraft.vehicle_bench.category.locomotion", "RODAS");
        builder.add("gui.galacticraft.vehicle_bench.category.accessories", "ACESSÓRIOS");
        builder.add("gui.galacticraft.vehicle_bench.category.universal", "TODOS");
        builder.add("message.galacticraft.vehicle.aim_at_part", "Mire diretamente na peça instalada para removê-la");
        builder.add("message.galacticraft.vehicle.missing_gauge_item", "Você precisa ter o mostrador no inventário: %s");
        builder.add("key.categories.galacticraft", "Galacticraft");
        builder.add("key.galacticraft.cycle_rocket_symmetry", "Alternar Simetria Radial do Foguete (Shift+Tecla)");
        builder.add("key.galacticraft.rocket_les_abort", "Abortar Emergência do Foguete (LES)");
        builder.add("key.galacticraft.rocket_landing_gear", "Estender/Recolher Trem de Pouso do Foguete");
        builder.add("key.galacticraft.rocket_engine_cutoff", "Cortar Motores do Foguete (MECO)");
        builder.add("key.galacticraft.vehicle_panel", "Painel do Cockpit do Veículo");
        builder.add("key.galacticraft.aircraft_throttle_up", "Aumentar Throttle do Avião");
        builder.add("key.galacticraft.aircraft_throttle_down", "Reduzir Throttle do Avião");
        builder.add("key.galacticraft.aircraft_throttle_cutoff", "Cortar Throttle do Avião (0%)");
        builder.add("key.galacticraft.transporter_dock", "Transportador: Dockar / Erguer Foguete");
        builder.add("key.galacticraft.transporter_tilt", "Transportador: Erguer / Deitar Foguete");
        builder.add("key.galacticraft.vehicle_ignition", "Ligar/Desligar Motor do Veículo");
        builder.add("key.galacticraft.vehicle_brake", "Acionar/Soltar Freio de Mão");
        builder.add("key.galacticraft.vehicle_headlights", "Ligar/Desligar Faróis do Veículo");
        builder.add("key.galacticraft.vehicle_zoom_in", "Aumentar Zoom da Câmera do Veículo");
        builder.add("key.galacticraft.vehicle_zoom_out", "Diminuir Zoom da Câmera do Veículo");
        builder.add("item.galacticraft.rocket_transporter_chassis", "Chassi Transportador-Erguidor de Foguetes (Grande)");
        builder.add("item.galacticraft.vehicle_crate", "Caixa de Transporte de Veículo");
        builder.add("item.galacticraft.vehicle_wrench", "Chave de Montagem de Veículos");
        builder.add("item.galacticraft.drone_remote_controller", "Controle Remoto de Drone");
        builder.add("item.galacticraft.scout_rover_chassis", "Chassi Apollo LRV / LTV (Pequeno)");
        builder.add("item.galacticraft.utility_buggy_chassis", "Chassi NASA SEV Pressurizado (Médio)");
        builder.add("item.galacticraft.heavy_hauler_chassis", "Chassi NASA Mars 6x6 Habitat (Grande)");
        builder.add("item.galacticraft.micro_drone_chassis", "Chassi Micro-Drone Quadricóptero Ingenuity (Pequeno)");
        builder.add("item.galacticraft.light_helicopter_chassis", "Chassi Helicóptero Leve Pressurizado NASA (Médio)");
        builder.add("item.galacticraft.heavy_vtol_chassis", "Chassi VTOL Pesado de Carga Dragonfly (Grande)");
        builder.add("item.galacticraft.light_airplane_chassis", "Chassi Avião Elétrico Bush Plane NASA (Médio)");
        builder.add("item.galacticraft.cargo_airplane_chassis", "Chassi Avião Elétrico de Carga Planetária NASA (Grande)");
        builder.add("item.galacticraft.standard_wheel_set", "Roda Lunar de Malha");
        builder.add("item.galacticraft.heavy_tracks", "Módulo de Esteira Planetária");
        builder.add("item.galacticraft.rocker_bogie_6x6", "Roda Pesada Mars Rocker-Bogie");
        builder.add("item.galacticraft.coaxial_mars_rotor", "Rotor Coaxial de Alta RPM (Marte)");
        builder.add("item.galacticraft.heavy_lift_rotor", "Rotor Pesado Atmosférico");
        builder.add("item.galacticraft.vtol_thruster", "Propulsor VTOL Elétrico de Vácuo");
        builder.add("item.galacticraft.standard_airplane_wing", "Asa Aerodinâmica Composta");
        builder.add("item.galacticraft.high_aspect_mars_wing", "Asa Ultraleve de Alto Alongamento (Marte)");
        builder.add("item.galacticraft.heavy_cargo_wing", "Asa Reforçada de Carga Pesada");
        builder.add("item.galacticraft.electric_propeller", "Hélice Elétrica Brushless");
        builder.add("item.galacticraft.high_speed_ducted_fan", "Propulsor Elétrico Ducted Fan");
        builder.add("item.galacticraft.retractable_landing_gear", "Trem de Pouso Retrátil Oleopneumático");
        builder.add("item.galacticraft.battery_bank", "Banco de Baterias Veicular");
        builder.add("item.galacticraft.solar_array_module", "Módulo de Painel Solar");
        builder.add("item.galacticraft.rtg_core_module", "Núcleo Nuclear RTG");
        builder.add("item.galacticraft.lox_fuel_engine", "Motor Elétrico de Tração de Alta Potência");
        builder.add("gui.galacticraft.vehicle_panel.title", "Painel de Controle e Instrumentos");
        builder.add("gui.galacticraft.vehicle_ai.title", "Console de Missão Autônoma (Núcleo de IA)");
        builder.add("message.galacticraft.vehicle.ai.stuck_aborted", "Veículo autônomo preso após 3 tentativas de recuperação — missão pausada");
        builder.add("message.galacticraft.vehicle.ai.taxi_arrived", "Táxi Autônomo chegou à Estação #%s");
        builder.add("item.galacticraft.pilot_cockpit_seat", "Assento de Piloto");
        builder.add("item.galacticraft.passenger_seat", "Assento de Passageiro");
        builder.add("item.galacticraft.crew_bench_seat", "Banco de Tripulação NPC");
        builder.add("item.galacticraft.cargo_rack_bay", "Compartimento de Carga");
        builder.add("item.galacticraft.heavy_cargo_container", "Contêiner de Carga Pesada");
        builder.add("item.galacticraft.camera_mast_360", "Mastro de Câmera 360°");
        builder.add("item.galacticraft.geological_drill_arm", "Braço Perfurador Geológico");
        builder.add("item.galacticraft.ai_core_module", "Módulo Núcleo de IA");
        builder.add("item.galacticraft.gauge_speedometer", "Tela de Velocímetro");
        builder.add("item.galacticraft.gauge_battery_fuel", "Tela de Energia e Combustível");
        builder.add("item.galacticraft.gauge_atmosphere_o2", "Tela Atmosférica e O2");
        builder.add("item.galacticraft.gauge_compass_nav", "Tela de Bússola e GPS");
        builder.add("item.galacticraft.gauge_horizon_radar", "Tela de Horizonte e Direção");
        builder.add("vehicle.galacticraft.chassis.scout_rover", "Apollo LRV / LTV (Aberto)");
        builder.add("vehicle.galacticraft.chassis.utility_buggy", "NASA SEV Lunar Cruiser (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.heavy_hauler", "NASA Mars 6x6 Habitat (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.rocket_transporter", "Transportador-Erguidor Pesado de Foguetes (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.micro_drone", "Micro-Drone Ingenuity (Quadricóptero Remoto)");
        builder.add("vehicle.galacticraft.chassis.light_helicopter", "Helicóptero Leve NASA (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.heavy_vtol", "VTOL Pesado de Carga Dragonfly (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.light_airplane", "Avião Elétrico Bush Plane NASA (Pressurizado)");
        builder.add("vehicle.galacticraft.chassis.cargo_airplane", "Avião Elétrico de Carga Planetária NASA (Pressurizado)");
        builder.add("tooltip.galacticraft.drone_remote.linked", "Rádio Pareado: [%s]");
        builder.add("tooltip.galacticraft.drone_remote.unlinked", "Nenhum Drone Pareado");
        builder.add("tooltip.galacticraft.drone_remote.pair_hint", "Clique direito em um Micro-Drone para parear");
        builder.add("tooltip.galacticraft.drone_remote.fly_hint", "Clique direito no ar para pilotar (V: FPV/3ª Pessoa, X: Sair)");

        // UPGRADES ADAPTATIVOS DE PLATAFORMA (6 FAMILIAS x MK I-III)
        builder.add("item.galacticraft.platform_upgrade_assembly_mk1", "Módulo de Montagem e Solda de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_assembly_mk2", "Módulo de Montagem e Solda de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_assembly_mk3", "Módulo de Montagem e Solda de Plataforma (Mk III)");
        builder.add("item.galacticraft.platform_upgrade_propellant_mk1", "Módulo de Propelente e Criogenia de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_propellant_mk2", "Módulo de Propelente e Criogenia de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_propellant_mk3", "Módulo de Propelente e Criogenia de Plataforma (Mk III)");
        builder.add("item.galacticraft.platform_upgrade_safety_mk1", "Módulo de Segurança e Defesa de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_safety_mk2", "Módulo de Segurança e Defesa de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_safety_mk3", "Módulo de Segurança e Defesa de Plataforma (Mk III)");
        builder.add("item.galacticraft.platform_upgrade_maintenance_mk1", "Módulo de Manutenção e NDT de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_maintenance_mk2", "Módulo de Manutenção e NDT de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_maintenance_mk3", "Módulo de Manutenção e NDT de Plataforma (Mk III)");
        builder.add("item.galacticraft.platform_upgrade_telemetry_mk1", "Módulo de Telemetria e Comando de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_telemetry_mk2", "Módulo de Telemetria e Comando de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_telemetry_mk3", "Módulo de Telemetria e Comando de Plataforma (Mk III)");
        builder.add("item.galacticraft.platform_upgrade_power_mk1", "Módulo de Energia TRE e Logística de Plataforma (Mk I)");
        builder.add("item.galacticraft.platform_upgrade_power_mk2", "Módulo de Energia TRE e Logística de Plataforma (Mk II)");
        builder.add("item.galacticraft.platform_upgrade_power_mk3", "Módulo de Energia TRE e Logística de Plataforma (Mk III)");
        builder.add("tooltip.galacticraft.platform_upgrade.family.assembly", "Família: Montagem e Solda");
        builder.add("tooltip.galacticraft.platform_upgrade.family.propellant", "Família: Propelente e Criogenia");
        builder.add("tooltip.galacticraft.platform_upgrade.family.safety", "Família: Segurança e Defesa");
        builder.add("tooltip.galacticraft.platform_upgrade.family.maintenance", "Família: Manutenção, NDT e GSE");
        builder.add("tooltip.galacticraft.platform_upgrade.family.telemetry", "Família: Telemetria e Comando");
        builder.add("tooltip.galacticraft.platform_upgrade.family.power_logistics", "Família: Energia TRE e Logística");
        builder.add("tooltip.galacticraft.platform_upgrade.min_size", "Porte Mínimo da Plataforma: %s");
        builder.add("tooltip.galacticraft.platform_upgrade.build_time", "Tempo Base de Obra: %ss");
        builder.add("tooltip.galacticraft.platform_upgrade.interlock.blocks", "Interlock de Obra: Bloqueia Lançamento T-0");
        builder.add("tooltip.galacticraft.platform_upgrade.interlock.allows", "Interlock de Obra: Permite Lançamento T-0");

        // ANTENAS DATAPAD OS & APP FLIGHT OPS
        builder.add("item.galacticraft.datapad_antenna_mk1", "Antena de Telemetria DataPad (Mk I)");
        builder.add("item.galacticraft.datapad_antenna_mk2", "Antena CommNet Planetária DataPad (Mk II)");
        builder.add("item.galacticraft.datapad_antenna_mk3", "Antena Interplanetária DataPad (Mk III)");
        builder.add("tooltip.galacticraft.datapad_antenna.range.mk1", "Alcance: 512 blocos (mesma dimensão)");
        builder.add("tooltip.galacticraft.datapad_antenna.range.mk2", "Alcance: Toda a dimensão atual");
        builder.add("tooltip.galacticraft.datapad_antenna.range.mk3", "Alcance: Interplanetário (entre dimensões)");
        builder.add("tooltip.galacticraft.datapad_antenna.effective_rule", "Link Efetivo = min(Antena DataPad, Telemetria Plataforma)");
        builder.add("tooltip.galacticraft.datapad_antenna.install_hint", "Instale no slot dedicado do Aerospace DataPad OS (Flight Ops / Config.)");
        builder.add("tooltip.galacticraft.aerospace_manual.flight_ops_summary", "Flight Ops: Antena %s • %s Terminal(is) Pareado(s)");
        builder.add("gui.galacticraft.terminal.tab.operations", "OPERAÇÃO");
        builder.add("gui.galacticraft.terminal.tab.service", "SERVIÇO");
        builder.add("gui.galacticraft.terminal.tab.upgrades", "UPGRADES E DIAG.");
        builder.add("manual.galacticraft.app.machines", "Máquinas");
        builder.add("manual.galacticraft.app.flight_ops", "Flight Ops");
        builder.add("manual.galacticraft.machines.filter.all", "Todas");
        builder.add("manual.galacticraft.machines.filter.industrial", "Holo");
        builder.add("manual.galacticraft.machines.filter.multiblocks", "3D");
        builder.add("manual.galacticraft.machines.filter.chains", "Fluxos");
        builder.add("manual.galacticraft.workshop.filter.all", "Todos");
        builder.add("manual.galacticraft.workshop.filter.multiblocks", "3D");
        builder.add("manual.galacticraft.workshop.filter.machines", "Máq.");
        builder.add("manual.galacticraft.workshop.filter.alloys", "Ligas");
        builder.add("manual.galacticraft.flight_ops.sync", "SYNC");
        builder.add("manual.galacticraft.flight_ops.locked_title", "FLIGHT OPS BLOQUEADO — PESQUISA ENDGAME");
        builder.add("manual.galacticraft.flight_ops.locked_desc", "Desbloqueie Telemetria Quântica (Era 5) para telemetria ao vivo e disparo remoto.");
        builder.add("manual.galacticraft.flight_ops.open_research", "Abrir Árvore de Pesquisa");
        builder.add("manual.galacticraft.flight_ops.no_paired", "Sem terminais pareados");
        builder.add("manual.galacticraft.flight_ops.pair_hint", "Clique em um Terminal com o DataPad para parear");
        builder.add("manual.galacticraft.flight_ops.pair_hint_sub", "Suporta Hangares, Landing Pads e Vehicle Pads ilimitados (Shift+Clique despareia)");
        builder.add("manual.galacticraft.flight_ops.remote_launch", "DISPARO REMOTO");
        builder.add("manual.galacticraft.flight_ops.abort_launch", "ABORTAR");
        builder.add("manual.galacticraft.flight_ops.unpair", "DESPAREAR");
        builder.add("manual.galacticraft.settings.antenna", "Antena");
        builder.add("manual.galacticraft.settings.antenna_header", "SLOT DEDICADO DE ANTENA DATAPAD (FLIGHT OPS)");
        builder.add("message.galacticraft.flight_ops.paired", "[Flight Ops] Pareado: %s (Freq #%s)");
        builder.add("message.galacticraft.flight_ops.unpaired", "[Flight Ops] Despareado: %s");
        builder.add("message.galacticraft.flight_ops.locked", "[Flight Ops] Requer pesquisa endgame (Quantum Telemetry & Archive Cores)");
        builder.add("message.galacticraft.flight_ops.chunk_unloaded", "[Flight Ops] Chunk da plataforma remota está descarregado");
        builder.add("message.galacticraft.flight_ops.out_of_range", "[Flight Ops] Plataforma fora do alcance efetivo (Antena/Telemetria)");
        builder.add("message.galacticraft.flight_ops.horizontal_blocked", "[Flight Ops] Hangar Horizontal bloqueia lançamento em Survival (use TEL)");
        builder.add("message.galacticraft.drone_remote.linked", "Controle Remoto pareado ao Micro-Drone!");
        builder.add("message.galacticraft.drone_remote.not_linked", "Clique direito em um Micro-Drone primeiro para parear o controle");
        builder.add("message.galacticraft.drone_remote.out_of_range", "Micro-Drone pareado fora de alcance (máx. 128m) ou descarregado");
        builder.add("message.galacticraft.drone_remote.only_small_drone", "O Controle Remoto só pode ser pareado com Micro-Drones Pequenos");
        builder.add("message.galacticraft.vehicle.drone_use_remote", "Micro-Drone não tripulado: pareie e pilote usando o Controle Remoto de Drone");
        builder.add("message.galacticraft.vehicle.vacuum_rotor_blocked", "Sem atmosfera! Instale Propulsores VTOL Elétricos para voar no vácuo");
        builder.add("message.galacticraft.vehicle.vacuum_fixed_wing_blocked", "SEM ATMOSFERA — voo aerodinâmico desativado! Instale Propulsores VTOL Elétricos");
        builder.add("message.galacticraft.vehicle.thin_atmosphere_wings", "Atmosfera rarefeita demais para asas padrão — use Asas Ultraleves de Marte ou Propulsores VTOL");
        builder.add("message.galacticraft.vehicle.stall_warning", "ESTOL! Baixe o nariz e acelere [W] para recuperar sustentação");
        builder.add("message.galacticraft.vehicle.insufficient_twr", "Empuxo insuficiente (TWR %s) — use Rotores Coaxiais de Marte ou Propulsores VTOL");
        builder.add("message.galacticraft.vehicle.no_battery", "Bateria descarregada (0%) — instale Banco de Baterias, Painel Solar ou RTG");
        builder.add("message.galacticraft.vehicle.engine_off", "Motor desligado — pressione [M] no drone ou abra o painel [P] para ligar");
        builder.add("tooltip.galacticraft.vehicle.pressurized", "Cabine Pressurizada (Zero Consumo de O2)");
        builder.add("tooltip.galacticraft.vehicle_crate.ai_core", "Piloto Automático: Núcleo de IA Instalado");
        builder.add("container.galacticraft.rocket_cargo", "Porão de Carga");
        builder.add("container.galacticraft.vehicle_cargo", "Carga do Veículo");
        builder.add("gui.galacticraft.vehicle_fabricator.craft", "Fabricar");
        builder.add("tooltip.galacticraft.vehicle_crate.chassis", "Chassi: %s");
        builder.add("tooltip.galacticraft.vehicle_crate.footprint", "Espaço no Foguete: %sx%s slots");
        builder.add("tooltip.galacticraft.vehicle_crate.parts", "Peças Instaladas: %s/%s");
        builder.add("tooltip.galacticraft.vehicle_crate.mass", "Massa: %s kg");
        builder.add("tooltip.galacticraft.vehicle_chassis.hint", "Coloque no chão para montar as peças fisicamente");
        builder.add("tooltip.galacticraft.vehicle_part.type", "Hardpoint: %s");
        builder.add("tooltip.galacticraft.vehicle_part.size", "Porte: %s");
        builder.add("tooltip.galacticraft.vehicle_wrench.detach", "Clique direito no veículo: Desacopla última peça");
        builder.add("tooltip.galacticraft.vehicle_wrench.pack", "Shift + Clique direito: Empacota em Caixa de Carga");
        builder.add("message.galacticraft.vehicle.part_installed", "%s instalado em [%s]");
        builder.add("message.galacticraft.vehicle.part_removed", "Módulo desacoplado de [%s]");
        builder.add("message.galacticraft.vehicle.no_matching_hardpoint", "Nenhum hardpoint livre compatível");
        builder.add("message.galacticraft.vehicle.empty_chassis", "O chassi não possui módulos instalados");
        builder.add("message.galacticraft.vehicle.cannot_pack_occupied", "Desembarque todos os passageiros antes de empacotar");
        builder.add("message.galacticraft.vehicle.packed_crate", "Veículo empacotado em Caixa %sx%s");
        builder.add("message.galacticraft.vehicle.no_seat_installed", "Instale um Assento de Piloto antes de dirigir");
        builder.add("message.galacticraft.vehicle.missing_parts", "Peças obrigatórias faltando: %s");

        // Space Station Refactor (Phases 1-4)
        builder.add("block.galacticraft.gravity_normalizer", "Normalizador de Gravidade");
        builder.add("block.galacticraft.station_controller", "Controlador da Estação");
        builder.add("block.galacticraft.docking_port", "Porta de Acoplamento Orbital");
        builder.add("item.galacticraft.station_core_module", "Módulo Núcleo de Estação Espacial");
        builder.add("block.galacticraft.gravity_normalizer.description", "Gera campo de gravidade artificial ajustável (0,16g-2,00g) em modo Raio Aproximado ou Sala Selada com raio inversamente proporcional à força.");
        builder.add("block.galacticraft.station_controller.description", "Terminal de comando da estação orbital para telemetria (tempo em órbita, energia, oxigênio), nome, permissões da equipe e visibilidade pública/privada.");
        builder.add("block.galacticraft.docking_port.description", "Colar horizontal de acoplamento para foguetes modulares com sinalizadores de alinhamento e validação de corredor.");
        builder.add("ui.galacticraft.orbital_boundary_warning", "Aproximando-se do perímetro orbital — permaneça até 160m do núcleo");
        builder.add("ui.galacticraft.orbital_boundary_return", "Contenção orbital ativa — retornando suavemente ao núcleo da estação");
        builder.add("ui.galacticraft.gravity_normalizer.mode.approximate_radius", "Raio Aproximado");
        builder.add("ui.galacticraft.gravity_normalizer.mode.sealed_flood_fill", "Sala Selada");
        builder.add("ui.galacticraft.gravity_normalizer.preview_on", "Grade: ON");
        builder.add("ui.galacticraft.gravity_normalizer.preview_off", "Grade: OFF");
        builder.add("ui.galacticraft.station_core_required", "Lance um Módulo Núcleo de Estação Espacial no porão do foguete para fundar a estação!");
        builder.add("ui.galacticraft.station_limit_reached", "Limite orbital atingido: máximo de %s estações por corpo celeste!");
        builder.add("ui.galacticraft.docking_port.ready", "Porta de Acoplamento (%s): Pronta — Corredor livre");
        builder.add("ui.galacticraft.docking_port.approaching", "Porta de Acoplamento (%s): Nave em aproximação");
        builder.add("ui.galacticraft.docking_port.docked", "Porta de Acoplamento (%s): Acoplamento confirmado");
        builder.add("ui.galacticraft.docking_port.obstructed", "Porta de Acoplamento (%s): Corredor obstruído!");
        builder.add("ui.galacticraft.docking_port.boarded", "[ACOPLADO] Embarcado na nave — U / Espaço para desacoplar ou Shift para desembarcar");
        builder.add("ui.galacticraft.docking_port.rocket_full", "O foguete acoplado não possui assentos livres!");
        builder.add("ui.galacticraft.station_controller.locked", "TERMINAL BLOQUEADO");
        builder.add("ui.galacticraft.station_controller.no_power", "Sem Energia");
        builder.add("ui.galacticraft.station_controller.insert_battery", "Insira Bateria ou Cabo");
        builder.add("ui.galacticraft.station_controller.not_in_station", "Fora de Estação Orbital");
        builder.add("ui.galacticraft.station_controller.no_permission", "Apenas o dono ou membros da equipe podem alterar configurações!");
        builder.add("ui.galacticraft.station_controller.player_not_found", "Jogador '%s' não encontrado!");
        builder.add("ui.galacticraft.station_controller.tab.info", "INFO");
        builder.add("ui.galacticraft.station_controller.tab.config", "CONFIG");
        builder.add("ui.galacticraft.station_controller.tab.team", "EQUIPE");
        builder.add("ui.galacticraft.station_controller.orbit_time", "Órbita: %s");
        builder.add("ui.galacticraft.station_controller.owner", "Dono: %s");
        builder.add("ui.galacticraft.station_controller.save", "Salvar");
        builder.add("ui.galacticraft.station_controller.visibility_public", "Visibilidade: PÚBLICA");
        builder.add("ui.galacticraft.station_controller.visibility_private", "Visibilidade: PRIVADA");
        builder.add("ui.galacticraft.station_controller.read_only", "Somente leitura");
        builder.add("ui.galacticraft.station_controller.player_hint", "Nome do jogador...");
        builder.add("ui.galacticraft.station_controller.no_team", "Nenhum jogador na equipe");
        builder.add("ui.galacticraft.station_controller.team_count", "Equipe: %s membros");
        builder.add("ui.galacticraft.docking.auto_enabled", "[AUTO-DOCK] Piloto automático ativado — alinhando ao colar");
        builder.add("ui.galacticraft.docking.manual_enabled", "[RCS MANUAL] Controle manual ativo — WASD / Espaço-Shift / Q-E");
        builder.add("ui.galacticraft.docking.captured", "[ACOPLADO] Captura confirmada — Shift para desembarcar ou U para desacoplar");
        builder.add("ui.galacticraft.docking.misaligned_bounce", "[TOQUE DESALINHADO] Alinhe dX/dY <= 0,35m, Roll <= 5°, V <= 0,65m/s ou pressione G");
        builder.add("ui.galacticraft.docking.undocking", "[DESACOPLANDO] Impulso RCS reverso iniciado (3,0s)");
        builder.add("ui.galacticraft.docking.no_port_hover", "[ESPERA ORBITAL] Nenhuma porta livre — estacionando com segurança a 32m");
        builder.add("tooltip.galacticraft.station_module.footprint", "Espaço no Foguete: %sx%s slots");
        builder.add("tooltip.galacticraft.station_module.core", "Lance no porão de um foguete para implantar o núcleo da estação orbital em 0g.");

        // Difficulty profiles, selection screen, command, config & environmental HUD (pt_br)
        builder.add(Translations.Config.DEFAULT_WORLD_DIFFICULTY, "Dificuldade Padrão de Novos Mundos");
        builder.add(Translations.Config.DEFAULT_WORLD_DIFFICULTY_DESC, "Perfil padrão de sobrevivência do Galacticraft (Fácil, Normal, Hardcore) para novos mundos.");
        builder.add(Translations.Config.SHOW_DIFFICULTY_PROMPT, "Mostrar Tela de Dificuldade em Mundo Novo");
        builder.add(Translations.Config.SHOW_DIFFICULTY_PROMPT_DESC, "Abre automaticamente o seletor de dificuldade na primeira entrada em um mundo novo.");

        builder.add(Translations.Difficulty.EASY, "FÁCIL");
        builder.add(Translations.Difficulty.NORMAL, "NORMAL");
        builder.add(Translations.Difficulty.HARDCORE, "HARDCORE");
        builder.add(Translations.Difficulty.SCREEN_TITLE, "SELECIONE A DIFICULDADE");
        builder.add(Translations.Difficulty.SCREEN_SUBTITLE, "Vale para todo o mundo. Altere com /galacticraft difficulty");
        builder.add(Translations.Difficulty.SCREEN_FOOTER_HINT, "HUD adapta-se ao perfil escolhido");
        builder.add(Translations.Difficulty.SCREEN_CONFIRM, "CONFIRMAR PERFIL");
        builder.add(Translations.Difficulty.SCREEN_SELECT, "SELECIONAR");
        builder.add(Translations.Difficulty.SCREEN_SELECTED, "[ SELECIONADO ]");
        builder.add(Translations.Difficulty.METRIC_TEMPERATURE, "TEMPERATURA");
        builder.add(Translations.Difficulty.METRIC_PRESSURE, "PRESSÃO");
        builder.add(Translations.Difficulty.METRIC_RADIATION, "RADIAÇÃO");
        builder.add(Translations.Difficulty.METRIC_WEAR, "DESGASTE");
        builder.add(Translations.Difficulty.EASY_ROLE, "Explorador / Arcade");
        builder.add(Translations.Difficulty.EASY_TEMP, "0.25x - Leve");
        builder.add(Translations.Difficulty.EASY_PRESSURE, "10s aviso, 0.35x");
        builder.add(Translations.Difficulty.EASY_RAD, "0.35x, cai rápido");
        builder.add(Translations.Difficulty.EASY_WEAR, "DESLIGADO (0.0x)");
        builder.add(Translations.Difficulty.NORMAL_ROLE, "Recomendado");
        builder.add(Translations.Difficulty.NORMAL_TEMP, "1.0x - Realista");
        builder.add(Translations.Difficulty.NORMAL_PRESSURE, "8s aviso, 1.0x");
        builder.add(Translations.Difficulty.NORMAL_RAD, "1.0x, cai lento");
        builder.add(Translations.Difficulty.NORMAL_WEAR, "1.0x (1 módulo)");
        builder.add(Translations.Difficulty.HARDCORE_ROLE, "Simulação Real");
        builder.add(Translations.Difficulty.HARDCORE_TEMP, "2.0x - Extremo");
        builder.add(Translations.Difficulty.HARDCORE_PRESSURE, "2s aviso, 2.0x");
        builder.add(Translations.Difficulty.HARDCORE_RAD, "1.6x, persistente");
        builder.add(Translations.Difficulty.HARDCORE_WEAR, "1.75x (manual)");
        builder.add(Translations.Difficulty.COMMAND_CURRENT, "Dificuldade atual do Galacticraft: %s");
        builder.add(Translations.Difficulty.COMMAND_SET, "Dificuldade do Galacticraft definida para %s");
        builder.add(Translations.Difficulty.COMMAND_INVALID, "Dificuldade inválida '%s'. Use easy, normal ou hardcore.");

        builder.add(Translations.Environment.HUD_TITLE, "TELEMETRIA AMB.");
        builder.add(Translations.Environment.HUD_SEALED, "SELADO");
        builder.add(Translations.Environment.HUD_EXPOSED, "EXPOSTO");
        builder.add(Translations.Environment.HUD_SAFE, "SEGURO");
        builder.add(Translations.Environment.HUD_ALERT, "ALERTA");
        builder.add(Translations.Environment.HUD_DANGER, "PERIGO");
        builder.add(Translations.Environment.HUD_TEMP_SHORT, "TEMP");
        builder.add(Translations.Environment.HUD_PRES_SHORT, "PRES");
        builder.add(Translations.Environment.HUD_RAD_SHORT, "RAD");
        builder.add(Translations.Environment.HUD_DOSE, "DOSE");
        builder.add(Translations.Environment.HUD_BREACH_IN, "BRECHA EM %s");
        builder.add(Translations.Environment.HUD_BREACH_ACTIVE, "BRECHA ATIVA");
        builder.add(Translations.Environment.HUD_BODY_SHORT, "CORPO %s");
        builder.add(Translations.Environment.HUD_VACUUM, "VÁCUO");
        builder.add(Translations.Environment.HUD_HYPERBARIC, "HIPERB.");
        builder.add(Translations.Environment.HUD_NOMINAL, "NOMINAL");

        builder.add("death.attack.hypothermia", "%s congelou no frio extremo planetário");
        builder.add("death.attack.hypothermia.player", "%s congelou no frio extremo enquanto fugia de %s");
        builder.add("death.attack.hyperthermia", "%s sucumbiu ao calor extremo planetário");
        builder.add("death.attack.hyperthermia.player", "%s sucumbiu ao calor extremo enquanto fugia de %s");
        builder.add("death.attack.decompression", "%s sofreu descompressão explosiva no vácuo");
        builder.add("death.attack.decompression.player", "%s sofreu descompressão no vácuo enquanto fugia de %s");
        builder.add("death.attack.hyperbaric_crush", "%s foi esmagado pela pressão hiperbárica");
        builder.add("death.attack.hyperbaric_crush.player", "%s foi esmagado pela pressão hiperbárica enquanto fugia de %s");
        builder.add("death.attack.radiation", "%s recebeu uma dose letal de radiação ionizante");
        builder.add("death.attack.radiation.player", "%s recebeu uma dose letal de radiação enquanto fugia de %s");

        // Trajes Espaciais (Linha Dupla: 2 IVA + 4 EVA)
        builder.add(GCItems.IVA_FLIGHT_HELMET, "Capacete de Voo IVA");
        builder.add(GCItems.IVA_FLIGHT_CHESTPLATE, "Traje de Voo IVA (Torso)");
        builder.add(GCItems.IVA_FLIGHT_LEGGINGS, "Calças de Voo IVA");
        builder.add(GCItems.IVA_FLIGHT_BOOTS, "Botas de Voo IVA");
        builder.add(GCItems.IVA_ATMOS_HELMET, "Capacete Atmosférico IVA");
        builder.add(GCItems.IVA_ATMOS_CHESTPLATE, "Traje Atmosférico IVA (Torso)");
        builder.add(GCItems.IVA_ATMOS_LEGGINGS, "Calças Atmosféricas IVA");
        builder.add(GCItems.IVA_ATMOS_BOOTS, "Botas Atmosféricas IVA");
        builder.add(GCItems.EVA_ORBITAL_HELMET, "Capacete Orbital EVA");
        builder.add(GCItems.EVA_ORBITAL_CHESTPLATE, "Torso Orbital EVA (PLSS)");
        builder.add(GCItems.EVA_ORBITAL_LEGGINGS, "Calças Orbitais EVA");
        builder.add(GCItems.EVA_ORBITAL_BOOTS, "Botas Orbitais EVA");
        builder.add(GCItems.CRYO_THERMAL_HELMET, "Capacete Crio-Térmico EVA");
        builder.add(GCItems.CRYO_THERMAL_CHESTPLATE, "Torso Crio-Térmico EVA");
        builder.add(GCItems.CRYO_THERMAL_LEGGINGS, "Calças Crio-Térmicas EVA");
        builder.add(GCItems.CRYO_THERMAL_BOOTS, "Botas Crio-Térmicas EVA");
        builder.add(GCItems.HYPERBARIC_HAZARD_HELMET, "Capacete Hiperbárico EVA");
        builder.add(GCItems.HYPERBARIC_HAZARD_CHESTPLATE, "Exoesqueleto Hiperbárico EVA");
        builder.add(GCItems.HYPERBARIC_HAZARD_LEGGINGS, "Calças Hiperbáricas EVA");
        builder.add(GCItems.HYPERBARIC_HAZARD_BOOTS, "Botas Hiperbáricas EVA");
        builder.add(GCItems.MK4_DEEP_SPACE_HELMET, "Capacete Espaço Profundo Mk.IV");
        builder.add(GCItems.MK4_DEEP_SPACE_CHESTPLATE, "Armadura Espaço Profundo Mk.IV");
        builder.add(GCItems.MK4_DEEP_SPACE_LEGGINGS, "Calças Espaço Profundo Mk.IV");
        builder.add(GCItems.MK4_DEEP_SPACE_BOOTS, "Botas Espaço Profundo Mk.IV");

        builder.add(GCItems.PRESSURE_SEAL_MK1, "Módulo de Vedação de Pressão Mk.I");
        builder.add(GCItems.PRESSURE_SEAL_MK2, "Módulo de Vedação de Pressão Mk.II");
        builder.add(GCItems.THERMAL_REGULATOR_MK1, "Regulador Térmico Mk.I");
        builder.add(GCItems.THERMAL_REGULATOR_MK2, "Regulador Térmico Mk.II");
        builder.add(GCItems.CRYO_HEATER_MODULE, "Módulo Aquecedor Criogênico");
        builder.add(GCItems.RADIATION_SHIELD_MK1, "Blindagem de Radiação Mk.I");
        builder.add(GCItems.RADIATION_SHIELD_MK2, "Blindagem de Radiação Mk.II");
        builder.add(GCItems.ACID_NEUTRALIZER_MODULE, "Módulo Neutralizador de Ácido");
        builder.add(GCItems.SUIT_CAPACITOR_MODULE, "Módulo Capacitor de Traje");
        builder.add(GCItems.ANTI_RADIATION_PILL, "Pílula Anti-Radiação");
        builder.add(GCItems.RAD_AWAY_INJECTOR, "Injetor Rad-Away");

        builder.add("tag.item.galacticraft.suit_modules.pressure", "Módulos de Pressão do Traje");
        builder.add("tag.item.galacticraft.suit_modules.thermal", "Módulos Térmicos do Traje");
        builder.add("tag.item.galacticraft.suit_modules.radiation", "Módulos de Radiação do Traje");
        builder.add("tag.item.galacticraft.suit_modules.auxiliary", "Módulos Auxiliares do Traje");

        builder.add("key.galacticraft.toggle_suit_visor", "Abrir/Fechar Visor do Traje (Shift: Auto)");
        builder.add(Translations.Suit.CLASS_IVA, "[IVA] Traje de Voo e Pressão Atmosférica");
        builder.add(Translations.Suit.CLASS_EVA, "[EVA] Traje Pressurizado de Exploração a Vácuo");
        builder.add(Translations.Suit.TOOLTIP_TEMP, "Envelope Térmico: %s a %s");
        builder.add(Translations.Suit.TOOLTIP_PRESSURE_VACUUM, "Pressão: Vácuo (0.0 atm) até %s");
        builder.add(Translations.Suit.TOOLTIP_PRESSURE_IVA, "Pressão: %s-%s atm (Emergência Vácuo %sx)");
        builder.add(Translations.Suit.TOOLTIP_RADIATION, "Blindagem de Radiação: %s%%");
        builder.add(Translations.Suit.TOOLTIP_ACID_PARTIAL, "Resistência a Ácido: Parcial (Nuvens Altas)");
        builder.add(Translations.Suit.TOOLTIP_ACID_FULL, "Resistência a Ácido: Total (Superfície Sulfúrica)");
        builder.add(Translations.Suit.TOOLTIP_WEIGHT_IVA, "Mobilidade: 100% Velocidade (Sem Peso)");
        builder.add(Translations.Suit.TOOLTIP_WEIGHT_EVA, "Peso: -%s%% em 1.0g (0%% em 0g)");
        builder.add(Translations.Suit.TOOLTIP_VISOR_HINT, "Pressione [V] para Abrir/Fechar Visor (Shift+V: Auto)");
        builder.add(Translations.Suit.MODULE_BAY_PRESSURE, "Baia do Traje: Vedação de Pressão (Slot 1)");
        builder.add(Translations.Suit.MODULE_BAY_THERMAL, "Baia do Traje: Regulador Térmico (Slot 2)");
        builder.add(Translations.Suit.MODULE_BAY_RADIATION, "Baia do Traje: Blindagem Radiação (Slot 3)");
        builder.add(Translations.Suit.MODULE_BAY_AUXILIARY, "Baia do Traje: Sistemas Auxiliares (Slot 4)");
        builder.add(Translations.Suit.MODULE_BONUS_PRESSURE, "Pressão Máxima: %s");
        builder.add(Translations.Suit.MODULE_BONUS_BAILOUT, "Emergência Vácuo IVA: %s");
        builder.add(Translations.Suit.MODULE_BONUS_THERMAL_BOTH, "Faixa Térmica: %s / %s");
        builder.add(Translations.Suit.MODULE_BONUS_COLD, "Proteção Criogênica: %s");
        builder.add(Translations.Suit.MODULE_BONUS_RADIATION, "Atenuação de Radiação: +%s%%");
        builder.add(Translations.Suit.MODULE_BONUS_ACID, "Eleva Proteção contra Ácido Sulfúrico (+1 Nível)");
        builder.add(Translations.Suit.MODULE_BONUS_WEAR, "Redução de Desgaste do Traje: -%s%%");
        builder.add(Translations.Suit.TOOLTIP_RAD_REDUCTION, "Remove até %s mSv de radiação acumulada");
        builder.add(Translations.Suit.TOOLTIP_RAD_CLEAR_DEBUFFS, "Cura efeitos de envenenamento por radiação");
        builder.add(Translations.Suit.VISOR_OPENED, "[TRAJE] Visor do Capacete ABERTO (Despressurizado)");
        builder.add(Translations.Suit.VISOR_CLOSED, "[TRAJE] Visor do Capacete FECHADO (Hermético)");
        builder.add(Translations.Suit.VISOR_AUTO_ON, "[TRAJE] Visor Automático ATIVADO");
        builder.add(Translations.Suit.VISOR_AUTO_OFF, "[TRAJE] Visor Automático DESATIVADO");
        builder.add(Translations.Suit.RAD_TREATED, "[MED] Radiação removida %s (Dose: %s)");
        builder.add(Translations.Suit.GUI_TITLE, "EQUIPAMENTO EVA / IVA");
        builder.add(Translations.Suit.GUI_MODULES, "MÓDULOS");
        builder.add(Translations.Suit.GUI_LIFE_SUPPORT, "O2 / SUP.");
        builder.add(Translations.Suit.GUI_ACCESSORIES, "ACESS.");
        builder.add(Translations.Suit.GUI_TELEMETRY, "TELEMETRIA");
        builder.add(Translations.Suit.GUI_VISOR_SEALED, "VISOR: SELADO");
        builder.add(Translations.Suit.GUI_VISOR_OPEN, "VISOR: ABERTO");
        builder.add(Translations.Suit.GUI_NO_SUIT, "SEM TRAJE");
        builder.add(Translations.Suit.GUI_SEAL_HERMETIC, "HERMÉTICO");
        builder.add(Translations.Suit.GUI_SEAL_BAILOUT, "EMERG. %sx");
        builder.add(Translations.Suit.GUI_SEAL_BREACHED, "ABERTO");
        builder.add(Translations.Suit.GUI_WEIGHT, "PESO: -%s%% (1g)");

        // Fase 3: Desgaste Unificado de Peças, Manutenção de Máquinas & Reparo
        builder.add(GCItems.THERMAL_HEATING_COIL, "Bobina de Aquecimento Térmico");
        builder.add(GCItems.ACTUATOR_MODULE, "Módulo Atuador Servo");
        builder.add(GCItems.AEROSPACE_REPAIR_KIT, "Kit de Reparo Aeroespacial");
        builder.add(GCItems.LEAK_DETECTOR, "Detector de Vazamentos Atmosféricos");
        builder.add(GCItems.EMERGENCY_SEALANT, "Selante de Emergência de Casco");
        builder.add(GCBlocks.PRESSURE_GAUGE, "Manômetro de Pressão de Sala");
        builder.add(GCBlocks.KLAXON_ALARM, "Alarme Klaxon de Habitat");
        builder.add(GCBlocks.BULKHEAD_DOOR, "Porta Estanque de Antepara");
        builder.add(GCBlocks.METEOR_DEFLECTOR, "Defletor de Meteoros");
        builder.add(GCBlocks.TEMPORARY_SEALANT, "Espuma Selante Temporária");
        builder.add(GCItems.EM_SHIELDING_UPGRADE, "Upgrade de Blindagem EM");
        builder.add("gamerule.gcDisasterBlockDamage", "Dano a Blocos por Desastres do Galacticraft");
        builder.add("message.galacticraft.meteor_deflector.status", "Defletor de Meteoros: %s/%s gJ | Raio: %sm | Interceptados: %s");
        builder.add("message.galacticraft.em_shielding.installed", "Blindagem EM instalada: máquina agora imune a surtos eletromagnéticos.");
        builder.add("message.galacticraft.em_shielding.already_installed", "Esta máquina já possui Blindagem EM instalada.");
        builder.add("message.galacticraft.disaster.warning", "[ALERTA] %s detectado! Chegada em %ss.");
        builder.add("message.galacticraft.disaster.warning.notimer", "[ALERTA] %s detectado!");
        builder.add("message.galacticraft.disaster.started", "[DESASTRE] %s está ATIVO! Duração estimada: %ss.");
        builder.add("message.galacticraft.disaster.started.notimer", "[DESASTRE] %s está ATIVO!");
        builder.add("message.galacticraft.disaster.escalated", "[ESCALADA] %s intensificou-se para %s!");
        builder.add("message.galacticraft.disaster.subsiding", "[ATUALIZAÇÃO] %s enfraqueceu para %s.");
        builder.add("message.galacticraft.disaster.ended", "[NORMALIZADO] %s dissipou-se.");
        builder.add("hud.galacticraft.disaster.warning", "ALERTA: %s (%ss)");
        builder.add("hud.galacticraft.disaster.warning.notimer", "ALERTA: %s");
        builder.add("hud.galacticraft.disaster.active", "ATIVO: %s (%ss)");
        builder.add("hud.galacticraft.disaster.active.notimer", "ATIVO: %s");
        builder.add("hud.galacticraft.disaster.sat", "SAT");
        builder.add("hud.galacticraft.disaster.local", "LOC");
        builder.add("disaster.galacticraft.dust_electrostatic_storm", "Tempestade de Poeira Eletrostática");
        builder.add("disaster.galacticraft.meteor_shower", "Chuva de Meteoros");
        builder.add("disaster.galacticraft.solar_cme_storm", "Tempestade Solar CME");
        builder.add("disaster.galacticraft.cryogenic_cold_wave", "Onda de Frio Criogênico");
        builder.add("disaster.galacticraft.planetary_quake", "Terremoto Tectônico Planetário");
        builder.add("disaster.galacticraft.acid_rain_corrosive_fog", "Chuva Ácida e Névoa Corrosiva");
        builder.add("subtitles.galacticraft.disaster.dust_wind", "Tempestade de poeira uiva");
        builder.add("subtitles.galacticraft.disaster.cryo_wind", "Vento criogênico assobia");
        builder.add("subtitles.galacticraft.disaster.quake_rumble", "Solo treme profundamente");
        builder.add("subtitles.galacticraft.disaster.cme_hum", "Estática geomagnética zumbe");
        builder.add("subtitles.galacticraft.disaster.acid_sizzle", "Ácido sulfúrico chia");
        builder.add("subtitles.galacticraft.disaster.deflector_beam", "Defletor de meteoros dispara");
        builder.add("subtitles.galacticraft.disaster.warning_siren", "Alerta de desastre planetário");
        builder.add("subtitles.galacticraft.disaster.impact_thud", "Impacto sísmico de meteoro");
        builder.add("subtitles.galacticraft.disaster.em_arc", "Descarga de arco eletrostático");
        builder.add("subtitles.galacticraft.disaster.distant_thunder", "Trovão sulfúrico distante");
        builder.add("disaster.galacticraft.category.1", "CAT I — Leve");
        builder.add("disaster.galacticraft.category.2", "CAT II — Moderado");
        builder.add("disaster.galacticraft.category.3", "CAT III — Severo");
        builder.add("disaster.galacticraft.category.4", "CAT IV — Extremo");
        builder.add("manual.galacticraft.entry.planetary_disasters.title", "Desastres Planetários");
        builder.add("manual.galacticraft.entry.planetary_disasters.h1", "Motor de Eventos Planetários e Orbitais");
        builder.add("manual.galacticraft.entry.planetary_disasters.body1", "Cada corpo celeste apresenta eventos climáticos e geológicos dinâmicos após o período de graça inicial: tempestades de poeira eletrostática em Marte, chuvas de meteoros em mundos sem ar e estações, tempestades solares CME, ondas de frio criogênico, terremotos tectônicos (sismos lunares/marcianos) e tempestades ácidas em Vênus. O Analisador de Telemetria dobra o tempo de aviso prévio com suporte orbital.");
        builder.add("manual.galacticraft.entry.planetary_disasters.tip1", "Todos os impactos respeitam claims de proteção, a gamerule gcDisasterBlockDamage e nunca destroem baús nem máquinas (convertendo o impacto em desgaste reparável).");
        builder.add("manual.galacticraft.entry.meteor_deflector.title", "Defletor de Meteoros e Blindagem EM");
        builder.add("manual.galacticraft.entry.meteor_deflector.h1", "Defesa e Blindagem de Base");
        builder.add("manual.galacticraft.entry.meteor_deflector.body1", "Alimente um Defletor de Meteoros T2 com energia TRE para vaporizar automaticamente meteoros num raio de 32 blocos. Clique com o botão direito nas máquinas usando um Upgrade de Blindagem EM para imunizá-las contra surtos solares CME. Reforce janelas da base com Vidro de Vácuo Reforçado.");
        builder.add("manual.galacticraft.entry.meteor_deflector.tip1", "Desastres também geram recompensas: chuvas de meteoros deixam ferro meteórico e tempestades CME concedem +35% de ciência no Analisador de Telemetria.");
        builder.add("manual.galacticraft.hint.quantum_flight_ops", "Pesquise Núcleos de Supercomputação Quântica (Era 5) para liberar o app Flight Ops e a telemetria interplanetária Mk III.");
        builder.add("manual.galacticraft.entry.modular_hangar_3d.h1", "Plataformas Horizontais vs. Verticais e Portas I/O");
        builder.add("manual.galacticraft.entry.modular_hangar_3d.body1", "Hangares Horizontais (H1x1, H3x3) são focados em integração e manutenção: velocidade de montagem 1,5x, maior qualidade inicial e reparo 2x, mas bloqueiam lançamento em Survival (transporte o foguete até uma Plataforma Vertical ou de Pouso via TEL Crawler; Creative libera). Complexos Verticais (V1x1-V11x11) lançam diretamente e aplicam desgaste térmico T-0 nos motores, mitigado pelo Dilúvio de Água. Os Terminais não aceitam tubos nem cabos diretos: conecte-os nas 4 portas laterais coloridas automáticas do perímetro (Azul = Água, Laranja = Propelente/O2, Amarelo = Energia TRE, Verde = Carga).");
        builder.add("manual.galacticraft.entry.modular_hangar_3d.tip1", "Lançar em plataforma Vertical com o tanque de Dilúvio vazio exibe alerta amarelo de lançamento seco sem impedir T-0, mas aplica desgaste térmico integral no estágio 0.");
        builder.add("manual.galacticraft.entry.landing_pad_3d.h1", "Deck 3D com Balizas e Slots Secundários");
        builder.add("manual.galacticraft.entry.landing_pad_3d.body1", "Plataformas de Pouso (3x3 até 15x15) exibem deck 3D com grades de drenagem, postes de baliza anticolisão e portas laterais I/O automáticas. Abra a aba Upgrades e Diagnóstico do Terminal para instalar até 2 módulos adaptativos de Propelente e Criogenia, Segurança e Defesa ou Telemetria e Comando (teto por porte: 3x3 = Mk I, 5x5 = Mk II, 7x7+ = Mk III).");
        builder.add("manual.galacticraft.entry.landing_pad_3d.tip1", "Plataformas de Pouso funcionam imediatamente com 0 upgrades instalados e podem ser pareadas diretamente ao app Flight Ops do DataPad Aeroespacial.");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.title", "3D: Plataforma de Serviço e Recarga de Veículos");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.mb_title", "Plataforma Reforçada + Terminal de Veículos");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.caption", "Monte um deck plano 3x3 (rovers, drones, Astro Miner) ou 5x5 (VTOL, aviões, TEL) de Plataformas Reforçadas com um Terminal de Plataforma de Veículos na borda.");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.recipe", "Receita do Terminal de Veículos");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.recipe_cap", "Detecta automaticamente veículos modulares e Astro Miners estacionados para recarregar TRE, descarregar carga e restaurar 100% de integridade.");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.h1", "Serviço Automatizado de Frota e Teto Mk II");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.body1", "Conecte energia TRE na porta lateral Amarela e logística de itens na porta Verde (o Terminal em si não aceita cabos nem dutos). Veículos Modulares e Astro Miners estacionados recarregam bateria, descarregam carga e reparam desgaste até 100% com braços de serviço animados. A aba Upgrades expõe 2 slots internos restritos a Energia TRE e Logística e Manutenção, NDT e GSE (3x3 = Mk I, teto rígido 5x5 = Mk II).");
        builder.add("manual.galacticraft.entry.vehicle_pad_3d.tip1", "Instale Plataformas de Veículos em postos avançados de mineração para que rovers autônomos e Astro Miners recarreguem, descarreguem minérios e recondicionem brocas continuamente.");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.title", "Upgrades Adaptativos de Plataforma e Dilúvio");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.h1", "6 Famílias Adaptativas (Mk I -> Mk II -> Mk III)");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.body1", "Todas as plataformas compartilham 6 famílias unificadas de upgrades adaptativos (1 módulo por família) instalados diretamente na aba Upgrades e Diagnóstico do Terminal: (1) Montagem e Solda (+35%/+75%/+140% velocidade e qualidade), (2) Propelente e Criogenia (vazão 2x/4x/8x e -50%/-90%/-100% boil-off zero), (3) Segurança e Defesa (-35%/-65%/-90% desgaste T-0 e defesa Cat I-IV contra raios/meteoros), (4) Manutenção, NDT e GSE (relatório Weibull, reparo 90%/100%, troca de motor e -20% desgaste), (5) Telemetria e Comando (link 512b / Dimensão / Interplanetário e -3%/-7%/-12% combustível) e (6) Energia TRE e Logística (buffer 100k/500k/2M GJ e carga 2x/4x/8x). Slots internos e travas de tier escalam com o porte: 1x1=2 (Mk I), 3x3=3 (Mk I), 5x5=4 (Mk II), 7x7=5 (Mk II), 9x9/11x11=6 (Mk III).");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.tip1", "Substituição em bancada: remova um módulo Mk I da plataforma para fabricar o Mk II, e use o Mk II na receita do Mk III. Quebrar a plataforma devolve com segurança todos os upgrades instalados.");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.h2", "Obra Temporizada e Interlocks de Segurança");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.body2", "Instalar ou remover um upgrade executa uma obra temporizada salva em NBT: Mk I = 10s, Mk II = 25s, Mk III = 60s (escalado pela dificuldade: Fácil 0,5x, Normal 1,0x, Difícil 2,0x, Hardcore 3,0x, Creative 0s). Enquanto as Famílias 1-4 estiverem em obra, o interlock de proximidade bloqueia o lançamento T-0; as Famílias 5-6 permitem lançamento durante a obra. Instalar ou remover qualquer upgrade é estritamente bloqueado se o foguete estiver abastecido (> 0 mB) ou em contagem/montagem.");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.tip2", "Drene o propelente antes de trocar upgrades da plataforma e abasteça a porta lateral Azul com água para que complexos Verticais ativem o Dilúvio T-0.");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe1", "Upgrade de Montagem e Solda (Mk I)");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe1_cap", "Acelera a montagem de foguetes (+35%) e melhora a qualidade em hangares horizontais; evolui para Mk II e Mk III na bancada.");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe2", "Upgrade de Segurança e Defesa (Mk I)");
        builder.add("manual.galacticraft.entry.platform_adaptive_upgrades.recipe2_cap", "Ativa a mitigação do Dilúvio de Água (-35% desgaste T-0) e proteção Cat I-II; evolui para para-raios e defletor de meteoros em Mk II/III.");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.title", "Flight Ops e Antenas do DataPad");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.h1", "Telemetria Multi-Plataforma e Disparo Remoto");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.body1", "Pesquise Núcleos de Supercomputação Quântica (Era 5) para ativar o app Flight Ops no Aerospace DataPad OS (sempre liberado em Creative). Clique com o botão direito em qualquer Terminal de Hangar, Pouso ou Veículos formado segurando o DataPad para parear plataformas ilimitadas. Instale um Módulo Antena no slot dedicado de Configurações/Flight Ops do DataPad: Mk I alcança 512 blocos, Mk II alcança toda a dimensão e Mk III alcança distâncias interplanetárias. O alcance efetivo é sempre min(Tier da Antena do DataPad, Tier de Telemetria da Plataforma).");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.tip1", "O Flight Ops transmite telemetria 64-bit em tempo real de energia TRE, propelente, água do dilúvio, reparo de veículos, previsão de desastres Cat I-IV e comando remoto de lançamento/abortagem.");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe1", "Módulo Antena DataPad (Mk I)");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe1_cap", "Transceptor Flight Ops de curto alcance (512 blocos); exige Telemetria Mk I+ na plataforma pareada.");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe2", "Módulo Antena DataPad (Mk II)");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe2_cap", "Transceptor Flight Ops dimensional fabricado a partir do Mk I; exige Telemetria Mk II+ na plataforma pareada.");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe3", "Módulo Antena DataPad (Mk III)");
        builder.add("manual.galacticraft.entry.flight_ops_datapad.recipe3_cap", "Transceptor Flight Ops interplanetário banda Ka/laser fabricado a partir do Mk II; exige Telemetria Mk III na plataforma pareada.");
        builder.add("message.galacticraft.bulkhead.auto_on", "Contenção Automática da Antepara: ATIVADA");
        builder.add("message.galacticraft.bulkhead.auto_off", "Contenção Automática da Antepara: MANUAL");
        builder.add("message.galacticraft.bulkhead.override", "Abertura de Emergência da Antepara ativa (3s)");
        builder.add(Translations.MachineStatus.REPRESSURIZING, "Repressurizando");
        builder.add(Translations.MachineStatus.SEAL_LEAKING, "Rombo no Casco");
        builder.add(Translations.MachineStatus.SEAL_CONTAMINATED, "Atmosfera Contaminada");
        builder.add("message.galacticraft.leak_detector.leaks_found", "Detector de Vazamentos: %s ponto(s) de rombo destacados (10s)");
        builder.add("message.galacticraft.leak_detector.sealed", "Detector de Vazamentos: Sala selada (%s kPa, %s blocos)");
        builder.add("message.galacticraft.leak_detector.no_room", "Detector de Vazamentos: Nenhum recinto pressurizado detectado");
        builder.add("message.galacticraft.pressure_gauge.reading", "Sala #%s | %s kPa | O2 %s%% | %s | Rombos: %s");
        builder.add("message.galacticraft.pressure_gauge.unsealed", "Manômetro: Despressurizado / Vácuo");
        builder.add(Translations.MachineStatus.MISSING_COMPONENTS, "Peças Internas Ausentes");
        builder.add("wear.galacticraft.state.nominal", "Nominal");
        builder.add("wear.galacticraft.state.worn", "Desgastada");
        builder.add("wear.galacticraft.state.critical", "Crítica");
        builder.add("tooltip.galacticraft.part_wear", "Integridade: %s%% (%s)");
        builder.add("tooltip.galacticraft.repair_kit.charges", "Cargas de Campo: %s/%s");
        builder.add("tooltip.galacticraft.repair_kit.desc", "Restaura +%s%% de integridade em campo (teto %s%%)");
        builder.add("message.galacticraft.repair_kit.repaired", "[REPARO] %s restaurada: %s%% -> %s%%");
        builder.add("message.galacticraft.repair_kit.repaired_vehicle", "[REPARO] Hardpoint '%s' do veículo: %s%% -> %s%%");
        builder.add("message.galacticraft.repair_kit.cap_reached", "[REPARO] Limite de campo (%s%%) atingido - use a Bancada de Recondicionamento para 100%%");
        builder.add("message.galacticraft.repair_kit.nothing_to_repair", "[REPARO] Nenhuma peça desgastada abaixo de 85%% encontrada");
        builder.add("message.galacticraft.maintenance.installed", "[PEÇAS] Instalada %s (Espaço %s/%s)");
        builder.add("message.galacticraft.maintenance.swapped", "[PEÇAS] Trocada %s (Espaço %s/%s)");
        builder.add("ui.galacticraft.maintenance.title", "PEÇAS");
        builder.add("ui.galacticraft.maintenance.tooltip_title", "Peças Internas e Desgaste");
        builder.add("ui.galacticraft.maintenance.tooltip_integrity", "Integridade Média: %s%%");
        builder.add("ui.galacticraft.maintenance.tooltip_eff", "Eficiência: %s%%");
        builder.add("ui.galacticraft.maintenance.slot_empty", "Vazia - Não Instalada (0%)");
        builder.add("ui.galacticraft.maintenance.click_install", "Clique com a peça ou mão vazia para instalar");
        builder.add("ui.galacticraft.maintenance.click_swap", "Clique: pegar / trocar | Shift/Dir.: extrair rápido");
        builder.add("ui.galacticraft.maintenance.swap_all", "TROCAR TUDO");
        builder.add("ui.galacticraft.maintenance.all_short", "TUDO");
        builder.add("ui.galacticraft.maintenance.swap_all_tip", "Instala peças ausentes e substitui peças gastas do inventário");
        builder.add("ui.galacticraft.maintenance.easy_mode", "FÁCIL (0x DESG.)");

        // Fase 4: EVA RCS (SAFER), Acessórios Realistas, Legendas de Áudio Diegético, Óculos de Sensor & Manual 3D
        builder.add(GCItems.EVA_RCS_TANK, "Propulsor EVA RCS (SAFER)");
        builder.add(GCItems.INFINITE_RCS_TANK, "Propulsor EVA RCS Infinito");
        builder.add(GCItems.NITROGEN_TANK, "Tanque Auxiliar de Nitrogênio (N2)");
        builder.add("tooltip.galacticraft.nitrogen_tank.amount", "Nitrogênio (N2): %s (%s/%s bar)");
        builder.add("tooltip.galacticraft.nitrogen_tank.usage", "Equipe nos Acessórios (slots 4-7) junto ao EVA RCS como reserva extra de N2 (100% Isp)");
        builder.add(GCBlocks.CRYOGENIC_GAS_PLANT, "Planta Criogênica de Gases");
        builder.add(GCBlocks.CRYOGENIC_GAS_PLANT.getDescriptionId() + ".description", "Multibloco 3x2x2 que extrai atmosferas planetárias, liquefaça gases em propelentes/refrigerantes criogênicos (LOX, LH2, LCH4, LN2, LHe, LAr, LKr, LXe, N2O4) e pressuriza tanques de gás.");
        builder.add(Translations.MachineStatus.COMPRESSING_GAS, "Comprimindo Gás");
        builder.add(Translations.MachineStatus.NOT_ENOUGH_GAS, "Gás Insuficiente");
        builder.add(Translations.MachineStatus.MISSING_GAS_TANK, "Sem Tanque de Gás");
        builder.add(Translations.MachineStatus.INCOMPATIBLE_GAS, "Gás Incompatível");
        builder.add("tooltip.galacticraft.nitrogen_tank.refill", "Recarregue no Compressor de Gás, Fracionador Atmosférico ou na Bancada com Canister de Nitrogênio");
        builder.add("category.galacticraft.gas_pressurization", "Pressurização de Gás");
        builder.add("jei.galacticraft.rcs_refill_info", "Use o Compressor de Gás (insira qualquer gás via tubulação ou Canister de Fluido e coloque o tanque no slot de abastecimento) para pressurizar o Propulsor EVA RCS (N2 100% Isp / O2 70% Isp), Tanque Auxiliar de Nitrogênio, Tanques de O2 ou futuros cilindros. Também recarregável na Bancada com Canister de N2/O2.");
        builder.add("key.galacticraft.toggle_eva_rcs", "Ativar/Desativar Propulsor EVA RCS");
        builder.add("key.galacticraft.rcs_stabilize", "Freio Inercial EVA RCS");
        builder.add("tooltip.galacticraft.rcs.propellant", "Propelente: %s");
        builder.add("tooltip.galacticraft.rcs.pressure_gas", "Pressão: %s/%s bar [%s]");
        builder.add("tooltip.galacticraft.rcs.usage_hint", "Acessórios + Peitoral EVA | [H] Liga/Desliga | 0g 6-DOF e Baixa Gravidade (<=0,45g) Espaço | [Z] Freio");
        builder.add("message.galacticraft.rcs.missing_hardware", "O EVA RCS exige um Peitoral EVA e o Propulsor EVA RCS nos slots de Acessórios (4-7).");
        builder.add("message.galacticraft.rcs.disabled", "EVA RCS: DESLIGADO [Pressione H para ativar]");
        builder.add("message.galacticraft.rcs.enabled_zerog", "EVA RCS: ATIVO [0g 6-DOF | WASD + Espaço/Shift | Z Freio]");
        builder.add("message.galacticraft.rcs.enabled_lowg", "EVA RCS: ATIVO [Baixa Gravidade | Segure Espaço no ar | Z Amortecer]");
        builder.add("message.galacticraft.rcs.enabled_highg", "EVA RCS: ARMADO [Gravidade alta >0,45g — opera em 0g e baixa gravidade]");
        builder.add("ui.galacticraft.suit.tab_gear", "EQUIPAMENTO");
        builder.add("ui.galacticraft.suit.tab_plss", "MOCHILA %s/4");
        builder.add("ui.galacticraft.suit.rotate_hint", "Inverter Frente / Costas (ou arraste para girar 360°)");
        builder.add("ui.galacticraft.suit.creative_btn", "TRAJE / PLSS");
        builder.add("ui.galacticraft.tank.dump_short", "DUMP");
        builder.add("ui.galacticraft.tank.dump_title", "Esvaziar Tanque");
        builder.add("ui.galacticraft.tank.dump_hint", "Clique para limpar este tanque");
        builder.add("ui.galacticraft.tank.dump_empty", "Tanque já está vazio");
        builder.add("tooltip.galacticraft.shield_controller.depleted", "Status: DESCARREGADO (Recarregue no Módulo de Energia)");
        builder.add("tooltip.galacticraft.shield_controller.active_bonuses", "Campo Ativo: -60/+120°C | +100 atm | +25% Rad | +1 Ácido");
        builder.add("tooltip.galacticraft.shield_controller.requires_suit", "Amplifica o Traje Espacial equipado (0 gJ em espera; drena só sob perigo)");
        builder.add("message.galacticraft.shield_controller.collapsed", "[ESCUDO] Campo ativo colapsou (0 gJ) - recarregue o Controlador de Escudo!");
        builder.add("tooltip.galacticraft.frequency_module.channel", "Canal de Rádio UHF: %s");
        builder.add("tooltip.galacticraft.frequency_module.desc", "Restaura áudio externo no vácuo via sensores acústicos");
        builder.add("tooltip.galacticraft.frequency_module.scan_hint", "Shift + Botão Direito: Alterna canal e varre beacons próximos (256-512m)");
        builder.add("message.galacticraft.frequency_module.beacon_locked", "[UHF %s] Sinal Detectado: %s - %sm %s");
        builder.add("message.galacticraft.frequency_module.no_beacon", "[UHF %s] Nenhum beacon detectado em %sm");
        builder.add("tooltip.galacticraft.oxygen_mask.role", "Vedação facial respiratória para exploração IVA ou sem capacete");
        builder.add("tooltip.galacticraft.oxygen_mask.suit_note", "Opcional com capacete de Traje Espacial fechado (visor integrado)");
        builder.add("tooltip.galacticraft.oxygen_gear.role", "Regulador umbilical de O2 (obrigatório em IVA / sem traje)");
        builder.add("tooltip.galacticraft.oxygen_gear.eva_scrubber", "Upgrade EVA: Scrubber CO2 Circuito Fechado (-30% gasto O2)");
        builder.add("tooltip.galacticraft.oxygen_tank.pressure_duration", "Pressão: %s/%s bar | EVA Est.: ~%s");
        builder.add("tooltip.galacticraft.oxygen_tank.mass_1g", "Peso em 1,0g: -%s%% velocidade (0%% em 0g / Fácil)");
        builder.add("tooltip.galacticraft.oxygen_tank.hud_bar_time", "%s bar (~%s restantes)");
        builder.add("tooltip.galacticraft.sensor_glasses.inspect", "HUD de Engenheiro Aeroespacial: inspeciona energia, fluido e desgaste ao olhar");
        builder.add("tooltip.galacticraft.sensor_glasses.hardcore", "Upgrade Hardcore: desbloqueia telemetria numérica de temp/pressão/rad");
        builder.add("tooltip.galacticraft.sensor_glasses.slot_hint", "Cabe no slot de Capacete ou nos slots de Acessórios (4-7)");
        builder.add("tooltip.galacticraft.infinite", "INFINITO");
        builder.add("tooltip.galacticraft.suit.visor_button.toggle", "Clique: Abrir/Fechar Visor (V)");
        builder.add("tooltip.galacticraft.suit.visor_button.auto_on", "Shift+Clique: Auto-Visor [LIGADO]");
        builder.add("tooltip.galacticraft.suit.visor_button.auto_off", "Shift+Clique: Auto-Visor [DESLIGADO]");
        builder.add("ui.galacticraft.suit.visor_none", "VISOR --");
        builder.add("ui.galacticraft.suit.telemetry_rad", "RAD: %s%%");
        builder.add("ui.galacticraft.suit.acid_full", "ÁCIDO: TOTAL");
        builder.add("ui.galacticraft.suit.acid_part", "ÁCIDO: PARC.");
        builder.add("ui.galacticraft.suit.acid_none", "ÁCIDO: NENHUM");
        builder.add("tooltip.galacticraft.refurbish.part_input.title", "Entrada de Peça Aeroespacial (4 Domínios)");
        builder.add("tooltip.galacticraft.refurbish.part_input.desc", "Insira Trajes, Módulos, Peças de Veículos, Máquinas ou Foguetes gastos");
        builder.add("tooltip.galacticraft.refurbish.mat_input.title", "Material de Reparo ou Revestimento");
        builder.add("tooltip.galacticraft.refurbish.mat_input.repair", "Reparo: Chapas Alumínio/Aço/Titânio, Nióbio, Placa Ablativa");
        builder.add("tooltip.galacticraft.refurbish.mat_input.coat", "Revestimento Foguete: Chumbo, Ablativa, SOFI, Lonsdaleíta, C-103");
        builder.add("message.galacticraft.antirad.no_dose", "[MED] Dose de radiação já está nominal (0 mSv)");
        builder.add("message.galacticraft.rocket.landing_gear.deployed", "[TREM DE POUSO] Estendido");
        builder.add("message.galacticraft.rocket.landing_gear.retracted", "[TREM DE POUSO] Recolhido");
        builder.add("message.galacticraft.rocket.landing_gear.missing", "[TREM DE POUSO] Módulo landing_gear não equipado neste foguete.");

        // Legendas de Áudio Diegético do Traje
        builder.add("subtitles.galacticraft.suit.geiger_click", "Estalos do contador Geiger");
        builder.add("subtitles.galacticraft.suit.decompression_alarm", "Alarme de descompressão do traje");
        builder.add("subtitles.galacticraft.suit.thermal_alert", "Alerta térmico do traje");
        builder.add("subtitles.galacticraft.suit.repair_tool", "Ferramenta de reparo aeroespacial");
        builder.add("subtitles.galacticraft.suit.visor_seal", "Visor do capacete trava");
        builder.add("subtitles.galacticraft.suit.rcs_thruster", "Propulsores RCS de gás frio disparam");
        builder.add("subtitles.galacticraft.suit.oxygen_low", "Alerta de oxigênio baixo");
        builder.add("subtitles.galacticraft.suit.shield_overload", "Campo do escudo ativo colapsa");

        // Manual 3D — Entradas da Fase 4 (Dificuldades, Perigos Ambientais, Trajes/RCS/Acessórios, Desgaste Unificado)
        builder.add("manual.galacticraft.entry.difficulty_profiles.title", "Perfis de Dificuldade (Fácil / Normal / Hardcore)");
        builder.add("manual.galacticraft.entry.difficulty_profiles.h1", "Escolha o Nível de Simulação Aeroespacial");
        builder.add("manual.galacticraft.entry.difficulty_profiles.body1", "O Galacticraft 5 adapta sobrevivência planetária, HUD telemétrico, consumo metabólico de O2 e desgaste de peças em três perfis alteráveis a qualquer momento via /galacticraft difficulty: FÁCIL (HUD guiado completo, 0x desgaste, perigos suaves), NORMAL (telemetria essencial, sobrevivência realista equilibrada, 1 peça pré-instalada por máquina) e HARDCORE (HUD minimalista desbloqueável com Óculos de Sensor, dose de radiação persistente, montagem manual 3x3 de células e 1,75x desgaste).");
        builder.add("manual.galacticraft.entry.difficulty_profiles.info1", "Dica: Equipe os Óculos de Sensor em um slot de Acessório no modo Hardcore para inspecionar máquinas ao vivo e restaurar a telemetria numérica ambiental.");

        builder.add("manual.galacticraft.entry.planetary_hazards.title", "Perigos Planetários e Medicina Anti-Radiação");
        builder.add("manual.galacticraft.entry.planetary_hazards.h1", "Temperatura, Pressão e Radiação Ionizante");
        builder.add("manual.galacticraft.entry.planetary_hazards.body1", "Cada corpo celeste simula temperaturas reais NASA/JPL sincronizadas 1:1 com o ângulo solar do planeta, pressão barométrica (vácuo 0 atm, Vênus 92 atm e núcleos abissais de Gigantes Gasosos até 211+ atm) e radiação ionizante (até 500 mSv/h em Io e 225 mSv/h em Europa, enquanto Calisto fica segura fora dos cinturões de Júpiter!). Habitats selados, rovers pressurizados, foguetes e cavernas profundas neutralizam os perigos.");
        builder.add("manual.galacticraft.entry.planetary_hazards.warn1", "Monitore sua temperatura corporal (37C nominal) e dose acumulada (0-1000 mSv). Carregar um Núcleo Radioisotópico sem blindagem adiciona +12 mSv/h locais.");
        builder.add("manual.galacticraft.entry.planetary_hazards.h2", "Contramedidas e Descontaminação");
        builder.add("manual.galacticraft.entry.planetary_hazards.body2", "No modo Normal a radiação decai lentamente em abrigo; no Hardcore a dose acumulada é persistente e exige tratamento médico. Leve Pílulas Anti-Radiação (-250 mSv) e Injetores Rad-Away (-600 mSv + cura de debuffs) em missões jovianas.");
        builder.add("manual.galacticraft.entry.planetary_hazards.tip2", "Preste atenção nos alertas diegéticos do capacete: o contador Geiger acelera com a taxa mSv/h e vinhetas sutis de geada/calor/estática avisam antes do dano começar.");

        builder.add("manual.galacticraft.entry.spacesuits_and_gear.title", "Trajes 3D IVA/EVA, Propulsor RCS e Acessórios");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.h1", "Linha Dupla IVA vs. EVA e Vedação do Visor");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.body1", "Os trajes espaciais dividem-se em 2 Tiers IVA leves (0% peso, 3x-4x tempo de fuga no vácuo) e 4 Tiers EVA pesados (Orbital, Crio-Térmico, Hiperbárico, Mk.IV Espaço Profundo) com mochila PLSS 3D e visor animado (tecla V; Shift+V alterna Auto-Visor). Capacetes fechados integram vedação facial, peitorais EVA integram roteamento PLSS básico e os slots 8-11 recebem 4 módulos de melhoria (Pressão, Térmico, Radiação e Auxiliar).");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.tip1", "A proteção escala por peças equipadas (1/4=20%, 2/4=45%, 3/4=70%, 4/4=100% hermético). Abrir o visor permite comer, mas quebra a vedação no vácuo!");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.flow_title", "Progressão de Trajes Espaciais");
        builder.add("manual.galacticraft.flow.suit.s1", "IVA Voo / Atmosférico");
        builder.add("manual.galacticraft.flow.suit.d1", "0% peso, cabines pressurizadas, Titã e nuvens de Vênus");
        builder.add("manual.galacticraft.flow.suit.s2", "Tier 1: EVA Orbital");
        builder.add("manual.galacticraft.flow.suit.d2", "Vácuo contínuo (-120..+120C), Lua, Marte, Órbita e Asteroides");
        builder.add("manual.galacticraft.flow.suit.s3", "Tier 2: Crio-Térmico");
        builder.add("manual.galacticraft.flow.suit.d3", "-220..+280C, 55% Rad, Mercúrio, Calisto, Encélado e Titã");
        builder.add("manual.galacticraft.flow.suit.s4", "Tier 3: Hiperbárico");
        builder.add("manual.galacticraft.flow.suit.d4", "250 atm + Ácido Total, -250..+520C, Superfície de Vênus e Saturno");
        builder.add("manual.galacticraft.flow.suit.s5", "Tier 4: Mk.IV Profundo");
        builder.add("manual.galacticraft.flow.suit.d5", "500 atm, 98% Rad, -270..+700C, Io, Europa e Gigantes Gasosos");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.flow_cap", "Combine qualquer tier com Selo de Pressão, Regulador Térmico, Blindagem Anti-Rad e Neutralizador de Ácido.");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.h2", "Propulsor EVA RCS (SAFER), Escudo Ativo e Suporte de Vida");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.body2", "Equipe o Propulsor EVA RCS em Acessórios (slots 4-7) com qualquer peitoral EVA para manobrar livremente em vácuo 0g (WASD + Espaço/Shift; segure Z para freio inercial). Recarregue com Nitrogênio N2 (100% Isp) ou Oxigênio O2 (70% Isp no Compressor de Oxigênio). O Equipamento de O2 atua como Scrubber CO2 (-30% gasto O2) em trajes EVA; o Controlador de Escudo (120k gJ) amplifica o traje apenas sob perigo; o Módulo de Frequência restaura som no vácuo e varre beacons (Shift+Dir.); os Óculos de Sensor adicionam HUD de inspeção estilo engenharia.");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.info2", "Tanques de O2 COPV (150/220/300 bar) consomem conforme esforço metabólico e emitem alerta sonoro ao alternar do Tanque 1 para o Tanque 2 de reserva (SOP).");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.craft_rcs", "Propulsor EVA RCS (SAFER)");
        builder.add("manual.galacticraft.entry.spacesuits_and_gear.craft_rcs_cap", "Fabricado com Alumínio Comprimido, Válvulas Atmosféricas, Tanques Pequenos de O2 e Wafer Básico.");

        builder.add("manual.galacticraft.entry.part_wear.title", "Desgaste Unificado e Manutenção Aeroespacial");
        builder.add("manual.galacticraft.entry.part_wear.h1", "4 Domínios, Zero Quebra Permanente");
        builder.add("manual.galacticraft.entry.part_wear.body1", "Trajes e módulos, peças de veículos, componentes internos de máquinas e estágios de foguetes usam uma escala única de 0-100% (NOMINAL 50-100%, DESGASTADA 15-49%, CRÍTICA 0-14%). Nenhuma peça desaparece ao atingir 0%: apenas perde eficiência até ser reparada. No Normal, máquinas vêm pré-montadas com 1 módulo; no Hardcore, nascem vazias (0/N) e exigem instalação individual (ex.: 9 Wafers Solares 3x3 no Painel Solar) por clique direito ou pela aba lateral PEÇAS.");
        builder.add("manual.galacticraft.entry.part_wear.tip1", "Use o Kit de Reparo Aeroespacial em campo (+40% até teto de 85%) e restaure qualquer peça dos 4 domínios a 100% NOMINAL na Bancada de Recondicionamento.");
        builder.add("manual.galacticraft.entry.part_wear.craft_kit", "Kit de Reparo Aeroespacial");
        builder.add("manual.galacticraft.entry.part_wear.craft_kit_cap", "8 cargas de campo, recarregáveis na bigorna com Alumínio, Aço ou Estanho Comprimido.");

        // Checklists & hints parity (Mars / Venus / Aerostatic Giants)
        builder.add("manual.galacticraft.hint.lunar_deep_sky", "Instale um Telescópio de Observatório na Lua (vácuo natural) para mapear Marte, Vênus, Mercúrio e Asteroides.");
        builder.add("manual.galacticraft.hint.venus_hyperbaric", "Execute um ensaio hiperbárico de 92 atm em uma Câmara de Testes Ambientais em Vênus para certificar trajes hiperbáricos e cascos de chumbo.");
        builder.add("manual.galacticraft.hint.outer_ephemeris", "Construa um Telescópio de Observatório em Marte, Órbita ou Asteroides para mapear Júpiter, Saturno, Urano e Netuno.");
        builder.add("manual.galacticraft.check.oxygen_mask", "Máscara de Oxigênio (ou Capacete EVA Fechado)");
        builder.add("manual.galacticraft.check.oxygen_tank", "Tanque de Oxigênio Pressurizado");
        builder.add("manual.galacticraft.check.thermal_suit", "Traje Espacial EVA/IVA (Orbital / Crio-Térmico)");
        builder.add("manual.galacticraft.check.isothermal_t2", "Traje EVA Hiperbárico / Espaço Profundo (T3-T4)");
        builder.add("manual.galacticraft.check.lead_shielding", "Blindagem Anti-Ácido de Chumbo / Lonsdaleíta");
        builder.add("manual.galacticraft.check.data_drive", "Unidade de Dados Virgem (Telemetria de Voo)");
        builder.add("manual.galacticraft.entry.mars_checklist.title", "Checklist da Expedição a Marte");
        builder.add("manual.galacticraft.entry.mars_checklist.check_title", "Verificação ao Vivo para Missão em Marte");
        builder.add("manual.galacticraft.entry.venus_checklist.title", "Checklist Hiperbárico de Vênus (92 atm)");
        builder.add("manual.galacticraft.entry.venus_checklist.check_title", "Verificação Anti-Ácido e Pressão em Vênus");

        // Recipe Viewer Categories (REI / JEI / EMI) — Concise Aerospace V4 Titles
        builder.add(Translations.RecipeCategory.CIRCUIT_FABRICATOR, "Fabricação de Circuitos");
        builder.add(Translations.RecipeCategory.COMPRESSOR, "Compressão");
        builder.add(Translations.RecipeCategory.ELECTRIC_COMPRESSOR, "Compressão Elétrica");
        builder.add(Translations.RecipeCategory.ELECTRIC_FURNACE, "Fundição Elétrica");
        builder.add(Translations.RecipeCategory.ELECTRIC_ARC_FURNACE, "Forno a Arco Elétrico");
        builder.add(Translations.RecipeCategory.CANNING, "Enlatamento");
        builder.add(Translations.RecipeCategory.ROCKET_WORKBENCH, "Bancada de Foguetes");
        builder.add(Translations.RecipeCategory.METALLURGIC_INFUSING, "Infusão Metalúrgica");
        builder.add(Translations.RecipeCategory.CHEMICAL_LEACHING, "Lixiviação Química");
        builder.add(Translations.RecipeCategory.COMPOSITE_AUTOCLAVE, "Autoclave Compósitos");
        builder.add(Translations.RecipeCategory.ELECTROLYTIC, "Separação Eletrolítica");
        builder.add(Translations.RecipeCategory.SABATIER, "Reator Sabatier");
        builder.add(Translations.RecipeCategory.CENTRIFUGE, "Centrífuga Isotópica");
        builder.add(Translations.RecipeCategory.THERMAL_DESORPTION, "Dessorção Térmica");
        builder.add(Translations.RecipeCategory.FUSION_REACTOR, "Fusão Hélio-3");
        builder.add(Translations.RecipeCategory.GAS_PRESSURIZATION, "Pressurização de Gás");
        builder.add(Translations.RecipeCategory.REFINING, "Refinaria Combustível");
        builder.add(Translations.RecipeCategory.WATER_PURIFICATION, "Purificação de Água");
        builder.add(Translations.RecipeCategory.ATMOSPHERIC_FRACTIONATION, "Fracionador Atmosférico");
        builder.add(Translations.RecipeCategory.PART_ASSEMBLER, "Montador de Peças");
        builder.add(Translations.RecipeCategory.TELEMETRY_ANALYSIS, "Análise de Telemetria");
        builder.add(Translations.RecipeCategory.VEHICLE_FABRICATOR, "Bancada de Veículos");
        builder.add(Translations.RecipeCategory.AERO_REFURBISHMENT, "Recondicionamento Aero");
        builder.add(Translations.RecipeCategory.ZERO_G_RESEARCH, "Síntese Microgravidade");
        builder.add(Translations.RecipeCategory.ELECTRIC_ARC_FURNACE_BONUS_CHANCE, "%s%% Chance");

        // Machine Block Names for Recipe Viewers (PT-BR)
        builder.add("block.galacticraft.circuit_fabricator", "Fabricador de Circuitos");
        builder.add("block.galacticraft.compressor", "Compressor");
        builder.add("block.galacticraft.electric_compressor", "Compressor Elétrico");
        builder.add("block.galacticraft.electric_furnace", "Fornalha Elétrica");
        builder.add("block.galacticraft.electric_arc_furnace", "Forno a Arco Elétrico");
        builder.add("block.galacticraft.food_canner", "Enlatadora de Alimentos");
        builder.add("block.galacticraft.rocket_workbench", "Montador de Foguetes");
        builder.add("block.galacticraft.coal_generator", "Gerador a Carvão");
        builder.add("block.galacticraft.refinery", "Refinaria de Destilação");
        builder.add("block.galacticraft.water_purifier", "Purificador de Água");
        builder.add("block.galacticraft.oxygen_compressor", "Compressor de Oxigênio");
        builder.add("block.galacticraft.regolith_thermal_desorber", "Dessorvedor Térmico de Regolito");
        builder.add("block.galacticraft.isotopic_centrifuge", "Centrífuga Isotópica");
        builder.add("block.galacticraft.helium3_fusion_reactor", "Reator de Fusão Hélio-3");
        builder.add("block.galacticraft.vacuum_metallurgic_infuser", "Infusor Metalúrgico a Vácuo");
        builder.add("block.galacticraft.chemical_leaching_plant", "Planta de Lixiviação Química");
        builder.add("block.galacticraft.composite_autoclave", "Autoclave de Compósitos");
        builder.add("block.galacticraft.electrolytic_separator", "Separador Eletrolítico");
        builder.add("block.galacticraft.sabatier_chemical_reactor", "Reator Químico Sabatier");
        builder.add("block.galacticraft.telemetry_analyzer", "Analisador de Telemetria");
        builder.add("block.galacticraft.aero_refurbishment_bench", "Bancada de Recondicionamento");
        builder.add("block.galacticraft.zero_g_research_chamber", "Câmara de Pesquisa 0G");

        // Part Assembler UI (PT-BR)
        builder.add("ui.galacticraft.part_assembler.title", "MONTADOR AEROESPACIAL");
        builder.add("ui.galacticraft.part_assembler.title_category", "MONTADOR // %s");
        builder.add("ui.galacticraft.part_assembler.category.command", "CÁPSULA");
        builder.add("ui.galacticraft.part_assembler.category.engine", "MOTOR");
        builder.add("ui.galacticraft.part_assembler.category.tank", "TANQUE");
        builder.add("ui.galacticraft.part_assembler.category.adapter", "ADAPTADOR");
        builder.add("ui.galacticraft.part_assembler.category.payload", "CARGA");
        builder.add("ui.galacticraft.part_assembler.category.utility", "UTILIDADE");
        builder.add("ui.galacticraft.part_assembler.reset_camera", "Resetar Câmera 3D");
        builder.add("ui.galacticraft.part_assembler.pause_anim", "Pausar Animação 3D");
        builder.add("ui.galacticraft.part_assembler.test_anim", "Testar Animação 3D");
        builder.add("ui.galacticraft.part_assembler.no_anim", "Peça sem animação");
        builder.add("ui.galacticraft.part_assembler.livery_prefix", "Pintura: ");
        builder.add("ui.galacticraft.part_assembler.variant_single", "%s variante");
        builder.add("ui.galacticraft.part_assembler.variants_plural", "%s variantes paramétricas");
        builder.add("ui.galacticraft.part_assembler.base_qty", "Quantidade base: ");
        builder.add("ui.galacticraft.part_assembler.accepted_materials", "%s materiais aceitos (ver Compêndio)");
        builder.add("ui.galacticraft.part_assembler.parts_header", "PEÇAS: %s");
        builder.add("ui.galacticraft.part_assembler.incompatible_material", "Material incompatível!");
        builder.add("ui.galacticraft.part_assembler.ready_count", "\u2713 PRONTO (%s/%s)");
        builder.add("ui.galacticraft.part_assembler.slots_ready", "Slots: %s/%s prontos");
        builder.add("ui.galacticraft.part_assembler.no_3d_model", "Sem Modelo 3D");
        builder.add("ui.galacticraft.part_assembler.assembling_pct", "MONTANDO %s%%");
        builder.add("ui.galacticraft.part_assembler.drag_scroll", "Arraste/Scroll");
        builder.add("ui.galacticraft.part_assembler.diam", "Diâm:");
        builder.add("ui.galacticraft.part_assembler.top", "Topo:");
        builder.add("ui.galacticraft.part_assembler.height", "Altura:");
        builder.add("ui.galacticraft.part_assembler.fixed_dims", "Dimensões Fixas");
        builder.add("ui.galacticraft.part_assembler.walkable_interior", "Interior Transitável");
        builder.add("ui.galacticraft.part_assembler.radial_mount", "Montagem Radial");
        builder.add("ui.galacticraft.part_assembler.telemetry_live", "Prévia de Telemetria dos Materiais");
        builder.add("ui.galacticraft.part_assembler.telemetry_base", "Telemetria Base da Peça");
        builder.add("ui.galacticraft.part_assembler.active_traits", "Traços de Engenharia Ativos:");
        builder.add("ui.galacticraft.part_assembler.place_materials_hint", "Insira materiais na grade para prévia");
        builder.add("ui.galacticraft.part_assembler.slot_schematic", "PLANTA");
        builder.add("ui.galacticraft.part_assembler.slot_part", "PEÇA");
        builder.add("ui.galacticraft.part_assembler.slot_scrap", "SUCATA");
        builder.add("ui.galacticraft.part_assembler.inventory", "INVENTÁRIO");
        builder.add("ui.galacticraft.part_assembler.insert_schematic", "Insira uma PLANTA \u2192");
        builder.add("ui.galacticraft.part_assembler.or_recipe_3x3", "ou receita 3x3");

        // Aerospace V4 Recipe Viewer Telemetry (PT-BR)
        builder.add("ui.galacticraft.recipe.solid_fuel", "Combustível Sólido");
        builder.add("ui.galacticraft.recipe.time_energy", "%ss | %s GJ/t");
        builder.add("ui.galacticraft.recipe.time_fuel", "%ss | Combustível Sólido");
        builder.add("ui.galacticraft.recipe.time_xp_energy", "%ss | %s XP | %s GJ/t");
        builder.add("ui.galacticraft.recipe.time_xp_bonus", "%ss | %s XP | +%s%% Bônus");
        builder.add("ui.galacticraft.recipe.canning_footer", "Sela comida em latas pressurizadas");
        builder.add("ui.galacticraft.recipe.rocket_footer", "Montagem de Foguete Aeroespacial");
        builder.add("ui.galacticraft.recipe.fusion_footer", "%s GJ/t | Toro 3x3x3 | %s MK");
        builder.add("ui.galacticraft.recipe.centrifuge_gas_footer", "40k RPM | 20mB He-3 + 30mB He-4");
        builder.add("ui.galacticraft.recipe.gas_rcs_n2", "Compressor de Gás | N2 100%% Isp");
        builder.add("ui.galacticraft.recipe.gas_n2_tank", "Compressor de Gás | 224 bar N2");
        builder.add("ui.galacticraft.recipe.gas_rcs_o2", "Compressor Gás/O2 | O2 70%% Isp");
        builder.add("ui.galacticraft.recipe.refinery_footer", "1000mB Petróleo -> 1000mB Combustível | 60 GJ/t");
        builder.add("ui.galacticraft.recipe.water_ice_footer", "%smB H2O | %s GJ/t | Filtro: %s");
        builder.add("ui.galacticraft.recipe.water_acid_footer", "1000mB Ácido -> 500mB H2O | 60 GJ/t");
        builder.add("ui.galacticraft.recipe.atmo_footer", "%s | %s atm | 100 GJ/t");
        builder.add("ui.galacticraft.recipe.part_assembler_footer", "%ss | Planta CAD Aeroespacial");
        builder.add("ui.galacticraft.recipe.telemetry_footer", "+%s PC | +%s Domínio | %ss");
        builder.add("ui.galacticraft.recipe.vehicle_footer", "%s | Bancada de Veículos");
        builder.add("ui.galacticraft.recipe.refurb_footer", "%s | 100%% Integridade | 50 GJ/t");
        builder.add("ui.galacticraft.recipe.zerog_footer", "<= 0.01g | +%s PC | 110 GJ/t");
        builder.add("ui.galacticraft.recipe.filter_required", "Obrigatório");
        builder.add("ui.galacticraft.recipe.filter_optional", "Opcional");
        builder.add("ui.galacticraft.recipe.cad_spec", "ESP. CAD");
        builder.add("ui.galacticraft.recipe.cad_bench", "BANCADA");
        builder.add("ui.galacticraft.recipe.cad_materials", "PEÇAS: %s");
        builder.add("ui.galacticraft.recipe.cad_time", "TEMPO: %ss");
        builder.add("ui.galacticraft.recipe.coating.lead", "Blindagem Chumbo Rad/Ácido");
        builder.add("ui.galacticraft.recipe.coating.tps", "Proteção Térmica Ablativa");
        builder.add("ui.galacticraft.recipe.coating.sofi", "Isolamento Criogênico SOFI");
        builder.add("ui.galacticraft.recipe.coating.lonsdaleite", "Casco Hiperbárico Lonsdaleíta");
        builder.add("ui.galacticraft.recipe.coating.niobium", "Revestimento C-103 Alta Temp.");

        // Seletor Interativo de Andares do Elevador das Torres (V5x5..V11x11)
        builder.add("ui.galacticraft.elevator.title", "Controle do Elevador");
        builder.add("ui.galacticraft.elevator.status.ready", "PRONTO");
        builder.add("ui.galacticraft.elevator.status.moving", "EM TRÂNSITO");
        builder.add("ui.galacticraft.elevator.at_floor", "Parado: %s");
        builder.add("ui.galacticraft.elevator.heading_to", "Indo para: %s");
        builder.add("ui.galacticraft.elevator.calling", "Chamando elevador para %s...");
        builder.add("ui.galacticraft.elevator.here", "[VOCÊ]");
        builder.add("ui.galacticraft.elevator.capsule_tag", "[CÁPSULA]");
        builder.add("ui.galacticraft.elevator.hint", "Teclas 1-9 | Shift+Clique Chamar");
        builder.add("ui.galacticraft.elevator.floor.capsule_access", "Acesso à Cápsula");
        builder.add("ui.galacticraft.elevator.floor.ground", "Térreo");
        builder.add("ui.galacticraft.elevator.floor.lower_tower", "Torre Inferior");
        builder.add("ui.galacticraft.elevator.floor.mid_catwalk", "Passarela Média");
        builder.add("ui.galacticraft.elevator.floor.upper_catwalk", "Passarela Superior");
        builder.add("ui.galacticraft.elevator.floor.lower_service", "Deck de Serviço Inf.");
        builder.add("ui.galacticraft.elevator.floor.mid_umbilical", "Deck Umbilical Médio");
        builder.add("ui.galacticraft.elevator.floor.upper_umbilical", "Deck Umbilical Sup.");
        builder.add("ui.galacticraft.elevator.floor.crew_access", "Acesso da Tripulação");
        builder.add("ui.galacticraft.elevator.floor.olm_deck", "Mesa OLM");
        builder.add("ui.galacticraft.elevator.floor.booster_stage", "Deck do Propulsor");
        builder.add("ui.galacticraft.elevator.floor.qd_umbilical", "Deck Umbilical QD");
        builder.add("ui.galacticraft.elevator.floor.upper_stage", "Deck Estágio Superior");
        builder.add("ui.galacticraft.elevator.floor.chopsticks_deck", "Deck dos Chopsticks");
        builder.add("ui.galacticraft.elevator.floor.booster_deck", "Integração Propulsor");
        builder.add("ui.galacticraft.elevator.floor.core_stage", "Deck Estágio Central");
        builder.add("ui.galacticraft.elevator.floor.sky_crane_deck", "Deck da Ponte Aérea");
        builder.add("ui.galacticraft.elevator.floor.top_deck", "Deck Superior");

        // Laboratórios de Campus (vertical_11x11 Endgame)
        builder.add("campus_lab.galacticraft.ne_engineering", "Anexo de Engenharia (NE)");
        builder.add("campus_lab.galacticraft.nw_cleanroom", "Sala Limpa de Carga Útil (NW)");
        builder.add("campus_lab.galacticraft.se_propellant", "Bunker de Propelentes (SE)");
        builder.add("campus_lab.galacticraft.sw_crawler", "Baía de Crawler & GSE (SW)");
        builder.add("campus_lab.galacticraft.workbench.ne_characterization", "Bancada de Caracterização & Ensaio");
        builder.add("campus_lab.galacticraft.workbench.ne_tuning", "Console de Tuning & Overclock");
        builder.add("campus_lab.galacticraft.workbench.ne_weibull", "Estação de Simulação Weibull & FEA");
        builder.add("campus_lab.galacticraft.workbench.nw_optical", "Mesa Óptica & Metrologia de Satélites");
        builder.add("campus_lab.galacticraft.workbench.nw_tvac", "Câmara Térmica a Vácuo (TVAC)");
        builder.add("campus_lab.galacticraft.workbench.nw_astrobiology", "Rack de Astrobiologia & Hidroponia");
        builder.add("campus_lab.galacticraft.workbench.se_propellant_mixer", "Console de Mistura Livre de Propelentes");
        builder.add("campus_lab.galacticraft.workbench.se_gcms_static_fire", "Bancada de Queima Estática & GC/MS");
        builder.add("campus_lab.galacticraft.workbench.se_subcooling", "Manifold Criogênico Subcooling 2K");
        builder.add("campus_lab.galacticraft.workbench.sw_hover_rd", "Bancada P&D Hovercraft & Veículos");
        builder.add("campus_lab.galacticraft.workbench.sw_cnc", "Centro CNC 5-Eixos & Reforma");
        builder.add("campus_lab.galacticraft.workbench.sw_hydraulic_pit", "Prensa Hidráulica de Fadiga & Fosso");
        builder.add("ui.galacticraft.campus_lab.workbench_preview", "[%s] %s — Bancada pronta");
        builder.add("ui.galacticraft.campus_lab.cleanroom_door.opened", "Porta Hermética da Sala Limpa — ABERTA");
        builder.add("ui.galacticraft.campus_lab.cleanroom_door.closed", "Porta Hermética da Sala Limpa — FECHADA");
        builder.add("ui.galacticraft.lighting.title", "Painel de Iluminação");
        builder.add("ui.galacticraft.lighting.badge.auto_night", "AUTO · NOITE");
        builder.add("ui.galacticraft.lighting.badge.auto_day", "AUTO · DIA");
        builder.add("ui.galacticraft.lighting.btn.all_on", "Ligar Tudo");
        builder.add("ui.galacticraft.lighting.btn.all_off", "Apagar Tudo");
        builder.add("ui.galacticraft.lighting.btn.auto_on", "Auto: ON");
        builder.add("ui.galacticraft.lighting.btn.auto_off", "Auto: OFF");
        builder.add("ui.galacticraft.lighting.state.on", "LIGADA");
        builder.add("ui.galacticraft.lighting.state.off", "APAGADA");
        builder.add("ui.galacticraft.lighting.state.standby_day", "ESPERA DIA");
        builder.add("ui.galacticraft.lighting.zone.deck", "Deck e Perímetro");
        builder.add("ui.galacticraft.lighting.zone.tower", "Torre e Pórtico");
        builder.add("ui.galacticraft.lighting.zone.lab_ne", "Lab NE · Engenharia");
        builder.add("ui.galacticraft.lighting.zone.lab_nw", "Lab NW · Cleanroom");
        builder.add("ui.galacticraft.lighting.zone.lab_se", "Lab SE · Propelentes");
        builder.add("ui.galacticraft.lighting.zone.lab_sw", "Lab SW · Crawler & GSE");
        builder.add("ui.galacticraft.lighting.zone_on", "Iluminação [%s] — LIGADA");
        builder.add("ui.galacticraft.lighting.zone_off", "Iluminação [%s] — APAGADA");
        builder.add("ui.galacticraft.lighting.all_on", "Iluminação da Plataforma — TUDO LIGADO");
        builder.add("ui.galacticraft.lighting.all_off", "Iluminação da Plataforma — TUDO APAGADO");
        builder.add("ui.galacticraft.lighting.auto_on", "Sensor Fotoelétrico Dia/Noite — ATIVADO");
        builder.add("ui.galacticraft.lighting.auto_off", "Sensor Fotoelétrico Dia/Noite — MANUAL");
        builder.add("ui.galacticraft.lighting.hint", "1-6: Zona · A: Auto · ESC: Fechar");
        builder.add("commands.galacticraft.admin.platform.no_v11", "Nenhuma plataforma Vertical 11x11 formada encontrada em até 96 blocos");
        builder.add("commands.galacticraft.admin.platform.unknown_lab", "Laboratório de campus desconhecido '%s' (use ne, nw, se, sw ou all)");
        builder.add("commands.galacticraft.admin.platform.lab_installed", "Upgrade de Laboratório de Campus instalado: %s");
        builder.add("commands.galacticraft.admin.platform.lab_removed", "Upgrade de Laboratório de Campus removido: %s");
        builder.add("commands.galacticraft.admin.platform.lab_status", "Laboratórios de Campus instalados: %s (%s/%s)");

        // Kits dos Campus Labs (Infraestrutura 11x11)
        builder.add("item.galacticraft.campus_lab_kit_ne_engineering", "Kit de Lab de Campus: Anexo de Engenharia (NE)");
        builder.add("item.galacticraft.campus_lab_kit_nw_cleanroom", "Kit de Lab de Campus: Sala Limpa de Carga Útil (NW)");
        builder.add("item.galacticraft.campus_lab_kit_se_propellant", "Kit de Lab de Campus: Bunker de Propelentes (SE)");
        builder.add("item.galacticraft.campus_lab_kit_sw_crawler", "Kit de Lab de Campus: Baía de Crawler & GSE (SW)");
        builder.add("tooltip.galacticraft.campus_lab_kit.requires_11x11", "Requer Plataforma Vertical 11x11 formada");
        builder.add("tooltip.galacticraft.campus_lab_kit.build_time", "Tempo base de obra: %ss (escala pela dificuldade)");
        builder.add("tooltip.galacticraft.campus_lab_kit.non_blocking", "Interdita apenas o Lab — rampa central liberada");

        // Fase 1B: Visor Aeroespacial, Multiblocos IE & Forno de Arco Industrial (3x2x2)
        builder.add("item.galacticraft.aerospace_visor", "Visor Aeroespacial");
        builder.add("tooltip.galacticraft.aerospace_visor.hud", "Exibe HUD diegético com telemetria e ações de sub-zonas 3D.");
        builder.add("tooltip.galacticraft.aerospace_visor.suit_integrated", "Equipe no elmo ou Acessórios (integrado automaticamente aos Capacetes Espaciais).");

        builder.add("block.galacticraft.metallurgy_core", "Núcleo de Metalurgia");
        builder.add("block.galacticraft.chemistry_core", "Núcleo de Química");
        builder.add("block.galacticraft.machining_core", "Núcleo de Usinagem");
        builder.add("block.galacticraft.propulsion_core", "Núcleo de Propulsão");
        builder.add("block.galacticraft.science_core", "Núcleo de Ciência e R&D");
        builder.add("block.galacticraft.aerospace_chassis", "Chassi Aeroespacial");
        builder.add("block.galacticraft.heavy_engineering_block", "Bloco de Engenharia Pesada");
        builder.add("block.galacticraft.universal_io_port", "Porta I/O Universal");
        builder.add("block.galacticraft.energy_io_port", "Porta I/O de Energia");
        builder.add("block.galacticraft.fluid_io_port", "Porta I/O de Fluido");
        builder.add("block.galacticraft.item_io_port", "Porta I/O de Itens");
        builder.add("block.galacticraft.reinforced_chamber_glass", "Vidro de Câmara Reforçada");
        builder.add("block.galacticraft.industrial_arc_furnace", "Forno de Arco Industrial");
        builder.add("block.galacticraft.industrial_multiblock_proxy", "Estrutura de Multibloco Industrial");

        builder.add("tooltip.galacticraft.core.wrench_hint", "Clique direito com a Chave Padrão após montar para iniciar a construção.");
        builder.add("tooltip.galacticraft.hold_shift_multiblocks", "Segure [Shift] para listar os multiblocos desta categoria.");
        builder.add("tooltip.galacticraft.core.metallurgy.list", "Multiblocos: Forno de Arco Industrial (3x2x2), Infusor a Vácuo, Autoclave, Dessorção de Regolito");
        builder.add("tooltip.galacticraft.core.chemistry.list", "Multiblocos: Refinaria de Destilação, Planta Criogênica, Reator Sabatier, Lixiviação Química");
        builder.add("tooltip.galacticraft.core.machining.list", "Multiblocos: Torno CNC Aeroespacial, Bancada de Foguetes, Baia de Veículos");
        builder.add("tooltip.galacticraft.core.propulsion.list", "Multiblocos: Bancada de Teste Estático da Base");
        builder.add("tooltip.galacticraft.core.science.list", "Multiblocos: Terminal R&D, Antena Data Link, Câmara Zero-G Orbital");

        builder.add("tooltip.galacticraft.structural.chassis", "Estrutura modular compartilhada para multiblocos industriais.");
        builder.add("tooltip.galacticraft.structural.heavy_engineering", "Bloco pesado de transformadores e transmissão industrial.");
        builder.add("tooltip.galacticraft.structural.universal_io", "Porta I/O Universal (aceita em Fácil e Normal).");
        builder.add("tooltip.galacticraft.structural.energy_io", "Porta Dedicada de Energia (exigida em Hardcore).");
        builder.add("tooltip.galacticraft.structural.fluid_io", "Porta Dedicada de Fluido (exigida em Hardcore).");
        builder.add("tooltip.galacticraft.structural.item_io", "Porta Dedicada de Itens (exigida em Hardcore).");
        builder.add("tooltip.galacticraft.structural.chamber_glass", "Vidro borossilicato reforçado para câmaras industriais.");

        builder.add("alloy.galacticraft.treatment.none", "Padrão");
        builder.add("alloy.galacticraft.treatment.annealed", "Recozido");
        builder.add("alloy.galacticraft.treatment.tempered", "Temperado");
        builder.add("alloy.galacticraft.treatment.refractory", "Refratário");
        builder.add("tooltip.galacticraft.alloy_formulation.summary", "Formulação da Liga: %s | %s");
        builder.add("tooltip.galacticraft.alloy_formulation.stats", "Massa %s%% | Pressão %s%% | Térmico +%s K");

        builder.add("subzone.galacticraft.arc_furnace.crucible", "Cadinho");
        builder.add("subzone.galacticraft.arc_furnace.crucible.hint", "Clique com metal/dopante para carregar ou mão vazia p/ retirar");
        builder.add("subzone.galacticraft.arc_furnace.lever", "Alavanca de Arco");
        builder.add("subzone.galacticraft.arc_furnace.lever.hint", "Clique para ligar/desligar a ignição do arco");
        builder.add("subzone.galacticraft.arc_furnace.quench", "Gaveta de Têmpera");
        builder.add("subzone.galacticraft.arc_furnace.quench.hint", "Clique para alternar Recozido / Temperado");
        builder.add("subzone.galacticraft.arc_furnace.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.arc_furnace.panel.hint", "Clique para abrir a GUI Industrial");

        builder.add("gui.galacticraft.arc_furnace.ratio", "%s");
        builder.add("gui.galacticraft.arc_furnace.arc_on", "ARCO");
        builder.add("gui.galacticraft.arc_furnace.arc_off", "DESL");
        builder.add("gui.galacticraft.arc_furnace.io_map", "Mapa I/O");
        builder.add("gui.galacticraft.io_floorplan.title", "Planta I/O");
        builder.add("gui.galacticraft.io_floorplan.hint", "Clique: alterar modo");
        builder.add("gui.galacticraft.io_port.disabled", "Desativado");
        builder.add("gui.galacticraft.io_port.energy", "Energia");
        builder.add("gui.galacticraft.io_port.item_in", "Entrada");
        builder.add("gui.galacticraft.io_port.item_out", "Saída");
        builder.add("gui.galacticraft.io_port.item_both", "Itens E/S");
        builder.add("gui.galacticraft.io_port.fluid_in", "Fluido E");
        builder.add("gui.galacticraft.io_port.fluid_out", "Fluido S");
        builder.add("tooltip.galacticraft.io_port.cycle_hint", "Clique esq.: próximo | Clique dir.: anterior");
        builder.add("tooltip.galacticraft.arc_furnace.thermal", "Temperatura do Cadinho: %s K");
        builder.add("tooltip.galacticraft.arc_furnace.ratio_hint", "Mistura %s: consome %s Base + %s Dopante -> %s Ligas (clique para alternar)");
        builder.add("tooltip.galacticraft.arc_furnace.treatment_hint", "Alterna a têmpera (Padrão, Recozido -massa, Temperado +pressão)");
        builder.add("tooltip.galacticraft.arc_furnace.arc_hint", "Liga/desliga a ignição do arco elétrico");

        builder.add("manual.galacticraft.multiblock.project_hologram", "Projetar Holograma no Mundo");
        builder.add("manual.galacticraft.multiblock.mode_3d", "Design 3D");
        builder.add("manual.galacticraft.multiblock.mode_blocks", "Blocos");
        builder.add("manual.galacticraft.multiblock.drag_hint_3d", "Arraste para girar a máquina 3D");
        builder.add("tooltip.galacticraft.waila.assembling", "Montando: %s%%");
        builder.add("tooltip.galacticraft.waila.status_active", "Status: Ativo (%s%%)");
        builder.add("tooltip.galacticraft.waila.status_idle", "Status: Em Espera");
        builder.add("tooltip.galacticraft.waila.energy", "Energia: %s / %s");
        builder.add("message.galacticraft.hologram.projected", "Holograma projetado: %s (DataPad: ancorar / Shift: camada | Criativo Shift+Chave: montar)");
        builder.add("message.galacticraft.hologram.anchored", "Holograma de multibloco ancorado em %s");
        builder.add("message.galacticraft.hologram.layer", "Camada do holograma %s / %s");
        builder.add("message.galacticraft.hologram.cleared", "Holograma de multibloco removido");

        builder.add("manual.galacticraft.entry.industrial_arc_furnace.title", "Forno de Arco Industrial (3x2x2)");
        builder.add("manual.galacticraft.entry.industrial_arc_furnace.mb_title", "Forno de Arco Industrial 3x2x2");
        builder.add("manual.galacticraft.entry.industrial_arc_furnace.caption", "Clique direito no Núcleo de Metalurgia com a Chave Padrão para montar em 4 etapas.");
        builder.add("manual.galacticraft.entry.industrial_arc_furnace.h1", "Sub-Zonas 3D e Formulação de Ligas");
        builder.add("manual.galacticraft.entry.industrial_arc_furnace.body1", "Carregue metais base e dopantes direto no cadinho frontal aberto (ou clique com a mão vazia para retirar lingotes prontos) e clique no Painel de Controle à esquerda para abrir a GUI. Abra a aba lateral Planta I/O para configurar livremente cada porta física (#1-#3) entre Energia, Entrada, Saída, Itens E/S ou Desativado. Use o Visor Aeroespacial (ou Capacete Espacial) para telemetria diegética.");
        builder.add("manual.galacticraft.entry.industrial_arc_furnace.tip1", "No modo Hardcore, substitua as Portas I/O Universais por Portas Dedicadas de Energia (#1) e Itens (#2/#3) antes da montagem.");

        // Fase 2A — Ligas Semi-Customizadas, Multiblocos de Metalurgia, Prensa/Laminadora & GUIs Clássicas
        builder.add("item.galacticraft.steel_ingot", "Lingote de Aço");
        builder.add("item.galacticraft.bronze_ingot", "Lingote de Bronze");
        builder.add("item.galacticraft.compressed_lead", "Chumbo Comprimido");
        builder.add("block.galacticraft.industrial_rolling_press", "Prensa / Laminadora Industrial");

        builder.add("alloy.galacticraft.form.ingot", "Lingote");
        builder.add("alloy.galacticraft.form.sheet", "Chapa");
        builder.add("alloy.galacticraft.form.plate", "Placa");
        builder.add("alloy.galacticraft.form.profile", "Perfil");

        builder.add("alloy.galacticraft.canonical.carbon_steel", "Aço Carbono");
        builder.add("alloy.galacticraft.canonical.naval_bronze", "Bronze Naval");
        builder.add("alloy.galacticraft.canonical.al_si_light", "Al-Si Leve");
        builder.add("alloy.galacticraft.canonical.duralumin", "Duralumínio (Al-Cu)");
        builder.add("alloy.galacticraft.canonical.meteoric_steel", "Aço Meteórico");
        builder.add("alloy.galacticraft.canonical.ferroniobium_hsla", "Ferronióbio HSLA");
        builder.add("alloy.galacticraft.canonical.desh_silicon", "Desh-Silício");
        builder.add("alloy.galacticraft.canonical.armored_desh", "Desh Blindado");
        builder.add("alloy.galacticraft.canonical.copv_composite", "Compósito COPV");
        builder.add("alloy.galacticraft.canonical.ti_6al_4v", "Titânio Aeroespacial (Ti-6Al-4V)");
        builder.add("alloy.galacticraft.canonical.niobium_c103", "Nióbio C-103");
        builder.add("alloy.galacticraft.canonical.palladium_niobium_superalloy", "Superliga Paládio-Nióbio");
        builder.add("alloy.galacticraft.canonical.al_mg_ultralight", "Al-Mg Superleve");

        builder.add("tooltip.galacticraft.alloy_formulation.summary_formed", "Liga: %s | %s | %s");
        builder.add("tooltip.galacticraft.alloy_formulation.pillars", "Integridade %s%% | Rad %s Sv/h | Ácido %s%% | Micro %s%%");
        builder.add("tooltip.galacticraft.alloy_formulation.chamber", "Bônus de Câmara / Bocal: +%s%%");

        builder.add("jei.galacticraft.alloy_formulation_guide.title", "Guia de Formulação de Ligas Aeroespaciais");
        builder.add("jei.galacticraft.alloy_formulation_guide", "Funda Metal Base + Dopante no Forno de Arco Industrial (T1-T2) ou Infusor Metalúrgico a Vácuo (T3-T4 e Refratário) nas proporções 80/20 (4:1), 70/30 (7:3) ou 60/40 (3:2). Dopantes não-metálicos rendem 1:1; metálicos conservam a massa total. Lamine lingotes formulados 1:1 na Prensa/Laminadora preservando 100% da formulação.");

        builder.add("gui.galacticraft.io_port.fluid", "Fluido");
        builder.add("gui.galacticraft.vacuum_infuser.pump_on", "VÁC ON");
        builder.add("gui.galacticraft.vacuum_infuser.pump_off", "VENT");
        builder.add("gui.galacticraft.autoclave.press_on", "PRESS");
        builder.add("gui.galacticraft.autoclave.press_off", "VENT");
        builder.add("gui.galacticraft.leaching.agit_on", "AGIT");
        builder.add("gui.galacticraft.leaching.agit_off", "PARAR");
        builder.add("gui.galacticraft.rolling_press.on", "LAMIN");
        builder.add("gui.galacticraft.rolling_press.off", "PARAR");
        builder.add("gui.galacticraft.machine.idle", "OCIOSO");

        builder.add("gui.galacticraft.fuel_loader.rocket", "FOGUETE");
        builder.add("gui.galacticraft.fuel_loader.pumping", "BOMBEANDO");
        builder.add("gui.galacticraft.fuel_loader.docked", "ACOPLADO");
        builder.add("gui.galacticraft.fuel_loader.no_pad", "SEM BASE");
        builder.add("gui.galacticraft.fuel_loader.umbilical_locked", "UMBILICAL TRAVADO • ZERO VAZAMENTO");
        builder.add("gui.galacticraft.fuel_loader.awaiting_rocket", "AGUARDANDO FOGUETE NA PLATAFORMA");

        builder.add("gui.galacticraft.cargo_loader.rocket_ok", "FOGUETE OK");
        builder.add("gui.galacticraft.cargo_loader.pad_ready", "BASE PRONTA");
        builder.add("gui.galacticraft.cargo_loader.no_pad", "SEM BASE");
        builder.add("gui.galacticraft.cargo_loader.cargo_bay", "PORÃO CARGA");
        builder.add("gui.galacticraft.cargo_loader.loading", "CARREGANDO >>");
        builder.add("gui.galacticraft.cargo_loader.staging", "AGUARDANDO");

        builder.add("subzone.galacticraft.vacuum_infuser.chamber", "Câmara de Vácuo");
        builder.add("subzone.galacticraft.vacuum_infuser.chamber.hint", "Clique com metal/dopante para carregar ou mão vazia p/ retirar");
        builder.add("subzone.galacticraft.vacuum_infuser.valve", "Válvula de Vácuo");
        builder.add("subzone.galacticraft.vacuum_infuser.valve.hint", "Clique para ligar/desligar a bomba de vácuo");
        builder.add("subzone.galacticraft.vacuum_infuser.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.vacuum_infuser.panel.hint", "Clique para abrir a GUI do Infusor a Vácuo");

        builder.add("subzone.galacticraft.autoclave.hatch", "Escotilha Pressurizada");
        builder.add("subzone.galacticraft.autoclave.hatch.hint", "Clique com fibra/resina para carregar ou mão vazia p/ retirar");
        builder.add("subzone.galacticraft.autoclave.valve", "Válvula de Pressão");
        builder.add("subzone.galacticraft.autoclave.valve.hint", "Clique para ligar/desligar a pressurização");
        builder.add("subzone.galacticraft.autoclave.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.autoclave.panel.hint", "Clique para abrir a GUI da Autoclave");

        builder.add("subzone.galacticraft.chemical_leaching.hopper", "Tanque Ácido e Funil");
        builder.add("subzone.galacticraft.chemical_leaching.hopper.hint", "Clique com minério bruto para carregar ou mão vazia p/ retirar");
        builder.add("subzone.galacticraft.chemical_leaching.valve", "Válvula de Agitação");
        builder.add("subzone.galacticraft.chemical_leaching.valve.hint", "Clique para ligar/desligar o agitador ácido");
        builder.add("subzone.galacticraft.chemical_leaching.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.chemical_leaching.panel.hint", "Clique para abrir a GUI de Lixiviação");

        builder.add("subzone.galacticraft.desorber.drum", "Tambor Rotativo");
        builder.add("subzone.galacticraft.desorber.drum.hint", "Clique com regolito para carregar ou mão vazia p/ retirar escória");
        builder.add("subzone.galacticraft.desorber.heater", "Aquecedor do Forno");
        builder.add("subzone.galacticraft.desorber.heater.hint", "Clique para ligar/desligar o aquecimento térmico");
        builder.add("subzone.galacticraft.desorber.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.desorber.panel.hint", "Clique para abrir a GUI do Dessorvedor");

        builder.add("subzone.galacticraft.rolling_press.rollers", "Mesa de Roletes");
        builder.add("subzone.galacticraft.rolling_press.rollers.hint", "Clique com lingote para laminar ou mão vazia p/ retirar chapa");
        builder.add("subzone.galacticraft.rolling_press.mode", "Seletor de Molde");
        builder.add("subzone.galacticraft.rolling_press.mode.hint", "Clique para alternar Chapa / Placa / Perfil");
        builder.add("subzone.galacticraft.rolling_press.panel", "Painel de Controle");
        builder.add("subzone.galacticraft.rolling_press.panel.hint", "Clique para abrir a GUI da Prensa/Laminadora");

        builder.add("manual.galacticraft.entry.vacuum_infuser.title", "Infusor Metalúrgico a Vácuo (3x2x2)");
        builder.add("manual.galacticraft.entry.vacuum_infuser.mb_title", "Infusor Metalúrgico a Vácuo 3x2x2");
        builder.add("manual.galacticraft.entry.vacuum_infuser.caption", "Monte no Núcleo de Metalurgia com a Chave Padrão para fundir superligas reativas T3-T4 sob vácuo de 5 Pa.");
        builder.add("manual.galacticraft.entry.vacuum_infuser.h1", "Superligas Reativas e Têmpera Refratária");
        builder.add("manual.galacticraft.entry.vacuum_infuser.body1", "Obrigatório para Titânio, Nióbio, Paládio, Magnésio, Lonsdaleíta, Gelo Superiônico, dopantes nobres e têmpera Refratária (+300 K). Também executa receitas legadas de infusão como Bobinas Supercondutoras.");
        builder.add("manual.galacticraft.entry.vacuum_infuser.tip1", "Coloque Gelo, Água ou Tanque de Nitrogênio no slot de Têmpera opcional para -25% tempo e -20% energia.");

        builder.add("manual.galacticraft.entry.composite_autoclave.title", "Autoclave de Compósitos (3x2x2)");
        builder.add("manual.galacticraft.entry.composite_autoclave.mb_title", "Autoclave de Compósitos 3x2x2");
        builder.add("manual.galacticraft.entry.composite_autoclave.caption", "Vaso de pressão pesado montado no Núcleo de Metalurgia para curar placas COPV, telhas TPS e SOFI.");
        builder.add("manual.galacticraft.entry.composite_autoclave.h1", "Cura Pressurizada e Formulação COPV");
        builder.add("manual.galacticraft.entry.composite_autoclave.body1", "Carregue fibras e resinas na grade 2x2. Placas de Fibra de Carbono recebem automaticamente a formulação COPV (-52% massa, 2.20x pressão, +20% capacidade de tanque). Forneça Petróleo, Combustível ou Água como catalisador para acelerar em 25%.");
        builder.add("manual.galacticraft.entry.composite_autoclave.tip1", "Compósitos COPV brilham em tanques pressurizados, mas têm baixa tolerância térmica e a ácido.");

        builder.add("manual.galacticraft.entry.chemical_leaching.title", "Planta de Lixiviação Química (3x2x2)");
        builder.add("manual.galacticraft.entry.chemical_leaching.mb_title", "Planta de Lixiviação Química 3x2x2");
        builder.add("manual.galacticraft.entry.chemical_leaching.caption", "Montada no Núcleo de Química para purificação úmida/ácida de minérios e recuperação de subprodutos.");
        builder.add("manual.galacticraft.entry.chemical_leaching.h1", "Multiplicação Ácida de Minérios");
        builder.add("manual.galacticraft.entry.chemical_leaching.body1", "Forneça Ácido Sulfúrico ou Água na Porta de Fluido #1 e minérios brutos na Porta #3 para render 2x-3x metais purificados além de subprodutos valiosos como Óxido de Nióbio e Urânio Bruto.");
        builder.add("manual.galacticraft.entry.chemical_leaching.tip1", "Configure as portas #1-#4 ao vivo na aba Planta I/O.");

        builder.add("manual.galacticraft.entry.regolith_desorber.title", "Dessorção Térmica de Regolito (3x2x2)");
        builder.add("manual.galacticraft.entry.regolith_desorber.mb_title", "Dessorção Térmica de Regolito 3x2x2");
        builder.add("manual.galacticraft.entry.regolith_desorber.caption", "Tambor rotativo no Núcleo de Metalurgia extraindo Gás Volátil Solar e Hélio-3 de regolito planetário.");
        builder.add("manual.galacticraft.entry.regolith_desorber.h1", "Condensador Duplo de Gás e Voláteis Secos");
        builder.add("manual.galacticraft.entry.regolith_desorber.body1", "Alimente regolito lunar ou mercuriano pelo funil superior para aquecer acima de 700C sob vácuo. Gás Volátil Solar sai pela Porta #3 enquanto traços de Hélio-3 condensam na Porta #5 junto à escória de silício/titânio.");
        builder.add("manual.galacticraft.entry.regolith_desorber.tip1", "Ilmenita Lunar rende 10x mais voláteis solares do que regolito lunar comum.");

        builder.add("manual.galacticraft.entry.rolling_press.title", "Prensa / Laminadora Industrial (2x1x1)");
        builder.add("manual.galacticraft.entry.rolling_press.h1", "Laminação 1:1 de Ligas Formuladas");
        builder.add("manual.galacticraft.entry.rolling_press.body1", "Laminadora hidráulica compacta 2x1x1 que converte lingotes puros ou formulados 1:1 em Chapa, Placa ou Perfil preservando 100% da formulação de liga para a Bancada de Foguetes.");
        builder.add("manual.galacticraft.entry.rolling_press.tip1", "Clique no Seletor de Molde direto no 3D ou na GUI para alternar entre Chapa, Placa e Perfil.");
        builder.add("manual.galacticraft.entry.rolling_press.recipe", "Prensa / Laminadora Industrial");
        builder.add("manual.galacticraft.entry.rolling_press.recipe_cap", "Fabrique cedo em T1-T2 para laminar lingotes formulados do Forno de Arco 1:1.");

        // Fase 2B: Química Real de Propelentes, Fluidos, Sub-zonas e Multiblocos Químicos
        builder.add(GCBlocks.LIQUID_N2O4, "Tetróxido de Dinitrogênio (N2O4)");
        builder.add(GCBlocks.LIQUID_NITROGEN, "Nitrogênio Líquido (LN2)");
        builder.add(GCBlocks.LIQUID_HELIUM, "Hélio Líquido (LHe)");
        builder.add(GCBlocks.LIQUID_ARGON, "Argônio Líquido (LAr)");
        builder.add(GCBlocks.LIQUID_KRYPTON, "Criptônio Líquido (LKr)");
        builder.add(GCItems.LIQUID_N2O4_BUCKET, "Balde de Tetróxido de Dinitrogênio (N2O4)");
        builder.add(GCItems.LIQUID_NITROGEN_BUCKET, "Balde de Nitrogênio Líquido (LN2)");
        builder.add(GCItems.LIQUID_HELIUM_BUCKET, "Balde de Hélio Líquido (LHe)");
        builder.add(GCItems.LIQUID_ARGON_BUCKET, "Balde de Argônio Líquido (LAr)");
        builder.add(GCItems.LIQUID_KRYPTON_BUCKET, "Balde de Criptônio Líquido (LKr)");
        builder.add(GCItems.SULFUR, "Enxofre");
        builder.add(GCItems.POLYMER_RESIN, "Resina Polimérica");
        builder.add(GCItems.SRB_PROPELLANT_GRAIN, "Grão Compósito SRB");

        builder.add("subzone.galacticraft.refinery.column", "Coluna de Destilação em Vidro");
        builder.add("subzone.galacticraft.refinery.column.hint", "Clique direito com baldes para abastecer Petróleo ou extrair RP-1");
        builder.add("subzone.galacticraft.refinery.valve", "Válvula de Corte");
        builder.add("subzone.galacticraft.refinery.valve.hint", "Clique para abrir ou fechar o fluxo de destilação");
        builder.add("subzone.galacticraft.refinery.byproduct", "Bandeja de Subproduto (Enxofre / Polímero)");
        builder.add("subzone.galacticraft.refinery.byproduct.hint", "Clique para coletar subproduto ou alternar corte Enxofre / Polímero");
        builder.add("subzone.galacticraft.refinery.panel", "Painel da Refinaria");
        builder.add("subzone.galacticraft.refinery.panel.hint", "Clique para abrir a GUI da Refinaria de Destilação");
        builder.add("gui.galacticraft.refinery.valve_on", "VÁLV. ON");
        builder.add("gui.galacticraft.refinery.valve_off", "VÁLV. OFF");
        builder.add("gui.galacticraft.refinery.cut_sulfur", "ENXOFRE");
        builder.add("gui.galacticraft.refinery.cut_polymer", "POLÍMERO");
        builder.add("gui.galacticraft.refinery.byproduct_tag", "SUB");
        builder.add("tooltip.galacticraft.refinery.boiler_temp", "Temperatura da Caldeira: %s °C");
        builder.add("tooltip.galacticraft.refinery.valve_hint", "Alternar válvula de corte de entrada de Petróleo");
        builder.add("tooltip.galacticraft.refinery.cut_hint", "Alternar corte sólido: Enxofre (SRB) ou Resina Polimérica (SOFI)");
        builder.add("tooltip.galacticraft.refinery.io_map_hint", "Abrir planta baixa de portas I/O do multibloco 2x3x2");

        builder.add("subzone.galacticraft.electrolytic_separator.cells", "Câmaras Duplas de Eletrólise");
        builder.add("subzone.galacticraft.electrolytic_separator.cells.hint", "Clique direito com baldes de Água ou vazios para transferência direta");
        builder.add("subzone.galacticraft.electrolytic_separator.switch", "Chave de Corrente e Fase");
        builder.add("subzone.galacticraft.electrolytic_separator.switch.hint", "Clique para ligar/desligar; Shift+Clique para alternar fase Cryo/Gás");
        builder.add("subzone.galacticraft.electrolytic_separator.panel", "Painel do Separador");
        builder.add("subzone.galacticraft.electrolytic_separator.panel.hint", "Clique para abrir a GUI do Separador Eletrolítico");
        builder.add("gui.galacticraft.electrolytic_separator.phase_gas", "GÁS");
        builder.add("gui.galacticraft.electrolytic_separator.phase_cryo", "CRIO");
        builder.add("gui.galacticraft.electrolytic_separator.power_on", "LIG");
        builder.add("gui.galacticraft.electrolytic_separator.power_off", "DESL");
        builder.add("tooltip.galacticraft.electrolytic_separator.stack_telemetry", "Pilha PEM: %s A @ %s mV");
        builder.add("tooltip.galacticraft.electrolytic_separator.phase_hint", "Alternar fase de saída: Líquido Criogênico (LH2/LOX) ou Gás (H2/O2)");
        builder.add("tooltip.galacticraft.electrolytic_separator.power_hint", "Ligar/desligar disjuntor de corrente contínua");
        builder.add(GCItems.MULTIBLOCK_PREVIEW, "Planta de Multibloco Industrial");
        builder.add(Translations.RecipeCategory.MULTIBLOCK_ASSEMBLY, "Montagem de Multibloco Industrial");
        builder.add(Translations.RecipeCategory.ALLOY_SMELTING, "Fundição de Ligas Aeroespaciais");
        builder.add("tooltip.galacticraft.multiblock_blueprint.generic", "Planta de Multibloco Industrial");
        builder.add("tooltip.galacticraft.multiblock_blueprint.size", "Estrutura: %sx%sx%s | Núcleo: %s");
        builder.add("tooltip.galacticraft.multiblock_blueprint.assemble_hint", "Monte no mundo com Chave Inglesa (R = blocos, U = receitas)");
        builder.add("ui.galacticraft.recipe.mb_size", "Tamanho: %sx%sx%s");
        builder.add("ui.galacticraft.recipe.mb_core", "Núcleo: %s");
        builder.add("ui.galacticraft.recipe.mb_ports", "Portas I/O: %s");
        builder.add("ui.galacticraft.recipe.mb_wrench", "Montar: Chave Inglesa");
        builder.add("ui.galacticraft.recipe.mb_footer", "Multibloco %sx%sx%s | %s");
        builder.add("ui.galacticraft.recipe.alloy_footer", "%s | %s | %s");

        builder.add("subzone.galacticraft.cryogenic_gas_plant.turbine", "Turbina de Admissão Atmosférica");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.turbine.hint", "Captura atmosfera real do planeta no modo Extração");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.mode_lever", "Alavanca Seletora de Modo");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.mode_lever.hint", "Clique para alternar Extrair Atmosfera / Liquefazer Gás");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.cryo_tanks", "Tanques Criogênicos com Visor");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.cryo_tanks.hint", "Clique direito com baldes ou canisters para transferir fluido");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.purge_valve", "Válvula de Purga");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.purge_valve.hint", "Clique para purgar o gás residual da câmara de entrada");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.panel", "Console Criogênico");
        builder.add("subzone.galacticraft.cryogenic_gas_plant.panel.hint", "Clique para abrir a GUI da Planta Criogênica de Gases");
        builder.add("gui.galacticraft.industrial.io_button", "E/S");
        builder.add("tooltip.galacticraft.industrial.io_hint", "Abrir painel de portas E/S do Multibloco 3D");
        builder.add("gui.galacticraft.cryogenic_gas_plant.mode_atmo", "ATMO");
        builder.add("gui.galacticraft.cryogenic_gas_plant.mode_liq", "LIQ");
        builder.add("tooltip.galacticraft.cryogenic_gas_plant.telemetry_atmo", "Extração Atmosférica: %s (%s atm)");
        builder.add("tooltip.galacticraft.cryogenic_gas_plant.telemetry_liq", "Liquefação Criogênica: -183 C (%s)");
        builder.add("tooltip.galacticraft.cryogenic_gas_plant.mode_hint", "Alternar Extrair Atmosfera / Liquefazer Gás");

        builder.add("subzone.galacticraft.sabatier.vessel", "Vaso Reator Catalítico");
        builder.add("subzone.galacticraft.sabatier.vessel.hint", "Clique direito com baldes ou canisters para transferir reagentes");
        builder.add("subzone.galacticraft.sabatier.catalyst", "Leito Catalisador (Nb / Pd)");
        builder.add("subzone.galacticraft.sabatier.catalyst.hint", "Clique segurando Nióbio ou Paládio para instalar catalisador");
        builder.add("subzone.galacticraft.sabatier.valves", "Válvulas de Reagentes");
        builder.add("subzone.galacticraft.sabatier.valves.hint", "Alimenta os reagentes A/B na câmara catalítica");
        builder.add("subzone.galacticraft.sabatier.button", "Botão de Reação");
        builder.add("subzone.galacticraft.sabatier.button.hint", "Clique para iniciar ou pausar a síntese catalítica");
        builder.add("subzone.galacticraft.sabatier.panel", "Painel do Reator Sabatier");
        builder.add("subzone.galacticraft.sabatier.panel.hint", "Clique para abrir a GUI do Reator Químico Sabatier");
        builder.add("gui.galacticraft.sabatier_chemical_reactor.power_on", "LIG");
        builder.add("gui.galacticraft.sabatier_chemical_reactor.power_off", "DESL");
        builder.add("tooltip.galacticraft.sabatier_chemical_reactor.telemetry", "Via: %s | Leito: %s / %s C");
        builder.add("tooltip.galacticraft.sabatier_chemical_reactor.power_hint", "Ligar/desligar disjuntor de síntese do reator");

        builder.add("manual.galacticraft.entry.refinery_3d.title", "Refinaria de Destilação (2x3x2)");
        builder.add("manual.galacticraft.entry.refinery_3d.mb_title", "Refinaria de Destilação 2x3x2");
        builder.add("manual.galacticraft.entry.refinery_3d.caption", "Torre de destilação 2x3x2 montada no Núcleo de Química. Converte Petróleo em RP-1 e Enxofre ou Resina Polimérica.");
        builder.add("manual.galacticraft.entry.refinery_3d.h1", "Destilação Fracionada e Cortes Petroquímicos");
        builder.add("manual.galacticraft.entry.refinery_3d.body1", "Abasteça Petróleo pela Porta #1 ou clique direito diretamente com baldes. Gera RP-1 e subprodutos sólidos (Enxofre ou Resina Polimérica) para grãos SRB e isolamento SOFI.");
        builder.add("manual.galacticraft.entry.refinery_3d.tip1", "Clique na Bandeja de Subproduto ou no botão de corte da GUI para alternar entre Enxofre e Resina Polimérica.");

        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.title", "Planta Criogênica de Gases (3x2x2)");
        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.mb_title", "Planta Criogênica de Gases 3x2x2");
        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.caption", "Multibloco 3x2x2 no Núcleo de Química que funde extração atmosférica, liquefação criogênica e compressão de tanques de gás.");
        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.h1", "Modo Duplo: Extrair Atmosfera e Liquefazer Gás");
        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.body1", "No modo Atmosfera extrai frações reais do planeta (CO2 em Marte, CH4 em Titã, He-3 e Xe nos Gigantes). Acione a Alavanca para Liquefazer Gás em LOX, LH2, LCH4, LN2, LHe, LAr, LKr, LXe e N2O4.");
        builder.add("manual.galacticraft.entry.cryogenic_gas_plant_3d.tip1", "Coloque tanques de O2, Nitrogênio ou EVA RCS no slot de compressão para pressurizá-los direto do buffer de entrada.");

        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.title", "Reator Químico Sabatier (3x2x2)");
        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.mb_title", "Reator Químico Sabatier 3x2x2");
        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.caption", "Reator catalítico 3x2x2 no Núcleo de Química para síntese ISRU de Methalox, Hidrazina, oxidante N2O4, Ácido Sulfúrico e grãos SRB.");
        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.h1", "Síntese Catalítica e Grãos Sólidos SRB");
        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.body1", "Insira um lingote não consumido de Nióbio (1.0x) ou Paládio (1.5x) no Leito Catalisador. Sintetiza LCH4, N2H4, N2O4, H2SO4 ou molda Grãos Compósitos SRB com Enxofre/Resina + LOX/N2O4.");
        builder.add("manual.galacticraft.entry.sabatier_reactor_3d.tip1", "Clique direito direto no Leito Catalisador 3D segurando Nióbio ou Paládio para trocar o catalisador sem abrir a GUI.");

        // 100% pt_br parity backfill for all remaining Galacticraft 5 keys
        GCPtBrBackfillTranslations.addAll(builder);
    }

    private static void addBiome(TranslationBuilder builder, ResourceKey<Biome> biome, String name) {
        builder.add("biome." + biome.location().getNamespace() + "." + biome.location().getPath(), name);
    }
}
