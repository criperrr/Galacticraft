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

package dev.galacticraft.mod.manual;

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchMilestone;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Canonical 8-stage realistic space-program progression catalog (60 concrete Tech Tree missions
 * separated by planetary stop: Earth -&gt; Orbit &amp; Station -&gt; Moon -&gt; Mars -&gt; Asteroids -&gt;
 * Mercury/Venus -&gt; Jupiter/Saturn -&gt; Uranus/Neptune).
 * <p>
 * Lives in common {@code dev.galacticraft.mod.manual} so unit tests can verify DAG integrity,
 * item IDs, research node references, and manual entry targets without requiring client classes.
 */
public final class ManualProgressionCatalog {
    public enum ActionTarget {
        WORKSHOP,
        ATLAS_PLANET,
        RESEARCH_NODE,
        CAMERA
    }

    public record CheckItem(
            @NotNull String label,
            @Nullable ResourceLocation itemId,
            int needCount,
            boolean critical,
            @Nullable ResourceLocation requiredResearch,
            @Nullable String requiredMilestone
    ) {
        public static CheckItem item(@NotNull String label, @NotNull String itemPath, int count, boolean critical) {
            return new CheckItem(label, Constant.id(itemPath), count, critical, null, null);
        }

        public static CheckItem research(@NotNull String label, @NotNull ResourceLocation researchNode, boolean critical) {
            return new CheckItem(label, null, 1, critical, researchNode, null);
        }

        public static CheckItem milestone(@NotNull String label, @NotNull String milestoneId, boolean critical) {
            return new CheckItem(label, null, 1, critical, null, milestoneId);
        }
    }

    public record MissionNode(
            @NotNull String id,
            int stageIdx,
            @NotNull String shortLabel,
            @NotNull String title,
            @NotNull ResourceLocation iconItemId,
            int gx,
            int gy,
            boolean major,
            @NotNull List<String> prerequisites,
            @NotNull String whyGate,
            @NotNull String unlocksToy,
            @NotNull List<CheckItem> checklist,
            @NotNull ActionTarget actionTarget,
            @NotNull String actionArg,
            @NotNull String actionLabel
    ) {
    }

    public record PlanetStage(
            @NotNull String id,
            int era,
            @NotNull String code,
            @NotNull String label,
            @NotNull String shortLabel,
            @NotNull String planetVisualId,
            @NotNull ResourceLocation atlasEntryId,
            float solarX,
            float solarY,
            @NotNull String twist,
            @NotNull List<MissionNode> nodes
    ) {
    }

    private static final List<PlanetStage> STAGES = new ArrayList<>();
    private static final Map<String, MissionNode> NODE_BY_ID = new LinkedHashMap<>();

    static {
        // STAGE 0: TERRA (8 missions)
        addStage("earth", 1, "FASE 1", "Terra", "Terra", "earth", ManualCatalog.ENTRY_ATLAS_EARTH, 0.15F, 0.54F,
                "Estudar da Terra & Prototipagem", List.of(
                        node("t1", 0, "Bancada P&D", "Bancada de Pesquisa (0 gJ/t)", "research_workbench", 13, 50, false, List.of(),
                                "Sua porta de entrada sem eletricidade: desbloqueia gerador, compressor e circuitos.",
                                "Desbloqueia: Compressor, Fabricador de Circuitos e Terminal P&D",
                                List.of(
                                        CheckItem.item("Craftar Bancada de Pesquisa", "research_workbench", 1, true),
                                        CheckItem.research("Concluir Prototipagem Terrestre", ResearchCatalog.EARTH_PROTOTYPING, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.EARTH_PROTOTYPING.toString(), "Ver Pesquisa ›"),
                        node("t2", 0, "Energia & Wafers", "Energia, Compressor & Circuitos", "circuit_fabricator", 31, 50, false, List.of("t1"),
                                "Toda máquina aeroespacial exige placas prensadas, energia gJ e Wafers de silício.",
                                "Desbloqueia: Placas comprimidas, Armazenamento gJ e Wafers",
                                List.of(
                                        CheckItem.item("Gerador a Carvão ou Painel Solar Básico", "coal_generator", 1, false),
                                        CheckItem.item("Compressor + Fabricador de Circuitos", "circuit_fabricator", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MACHINE_FABRICATOR.toString(), "Ver Receita 3×3 ›"),
                        node("t3", 0, "Telescópio", "Telescópio na Terra: Mapear a Lua", "observatory_telescope", 50, 22, true, List.of("t2"),
                                "Estude o céu da Terra primeiro! O Telescópio revela a órbita e minérios da Lua.",
                                "Marco MOON_OBSERVED + Atlas Lunar desbloqueado",
                                List.of(
                                        CheckItem.item("Construir Telescópio do Observatório", "observatory_telescope", 1, true),
                                        CheckItem.milestone("Observar a Lua à noite (MOON_OBSERVED)", ResearchMilestone.MOON_OBSERVED, true)
                                ), ActionTarget.ATLAS_PLANET, "moon", "Ver Lua no Atlas ›"),
                        node("t4", 0, "Nióbio & Liga", "Minerar Nióbio & Forno a Arco", "ferroniobium_ingot", 50, 50, false, List.of("t2"),
                                "Veios de Nióbio (Y -64..48) viram Ferronióbio (+15% integridade) no Forno a Arco.",
                                "Desbloqueia: Chapa Pesada T1 e estrutura de foguete",
                                List.of(
                                        CheckItem.item("Minerar Nióbio Bruto (Y -64..48)", "raw_niobium", 8, true),
                                        CheckItem.item("Fundir Lingote de Ferronióbio", "ferroniobium_ingot", 4, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_NIOBIUM.toString(), "Ver Fluxo Nióbio ›"),
                        node("t5", 0, "Teste Vácuo", "Câmara Ambiental (Teste de Vácuo)", "environmental_test_chamber", 50, 78, false, List.of("t2"),
                                "Teste seus selos herméticos em vácuo simulado na Terra antes de subir à órbita.",
                                "Marco VACUUM_TRIAL_CERTIFIED + Pesquisa de Selagem",
                                List.of(
                                        CheckItem.item("Construir Câmara de Teste Ambiental", "environmental_test_chamber", 1, true),
                                        CheckItem.milestone("Certificar Vácuo Simulado", ResearchMilestone.VACUUM_TRIAL_CERTIFIED, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.EARTH_VACUUM_SEALING.toString(), "Ver Pesquisa ›"),
                        node("t6", 0, "Oxigênio & EVA", "Sistema de Oxigênio & Traje EVA T1", "oxygen_mask", 70, 34, false, List.of("t4", "t5"),
                                "Acima da atmosfera há vácuo (0 atm). Sem O2 + Traje EVA Orbital você asfixia em segundos.",
                                "Desbloqueia: Sobrevivência no Vácuo (-120..+120°C)",
                                List.of(
                                        CheckItem.item("Máscara + Equipamento + Tanque O2", "oxygen_mask", 1, true),
                                        CheckItem.research("Pesquisar Equipamento Básico de O2", ResearchCatalog.BASIC_OXYGEN_GEAR, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.BASIC_OXYGEN_GEAR.toString(), "Ver Pesquisa O2 ›"),
                        node("t7", 0, "RP-1 & Rampa", "Refinaria RP-1 & Plataforma 3×3", "rocket_launch_pad", 70, 68, false, List.of("t4"),
                                "Refine Petróleo em RP-1 e monte a plataforma 3×3 com Carregador de Combustível.",
                                "Desbloqueia: Abastecimento e Montagem Modular",
                                List.of(
                                        CheckItem.item("Refinaria de Petróleo (RP-1)", "refinery", 1, false),
                                        CheckItem.item("9× Plataforma de Lançamento + Carregador", "rocket_launch_pad", 9, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_LAUNCH_PAD.toString(), "Ver Plataforma 3D ›"),
                        node("t8", 0, "Decolagem!", "Montar Foguete RP-1 & Subir à Órbita", "fuel_loader", 87, 50, true, List.of("t3", "t6", "t7"),
                                "Atingir 2800 m/s de Δv coloca sua agência na Era Espacial (Órbita da Terra)!",
                                "Desbloqueia Fase 2: Satélites & Estação Espacial 0G",
                                List.of(
                                        CheckItem.research("Desbloquear Foguetaria Era 1 (RP-1)", ResearchCatalog.ERA1_ROCKETRY, true),
                                        CheckItem.item("Carregador de Combustível abastecido", "fuel_loader", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_LAUNCH_PAD.toString(), "Ver Plataforma 3D ›")
                ));

        // STAGE 1: ÓRBITA & ESTAÇÃO 0G (7 missions)
        addStage("orbit", 1, "FASE 2", "Órbita & Estação", "Órbita", "station", ManualCatalog.ENTRY_ATLAS_EARTH, 0.26F, 0.30F,
                "Satélites, CommNet & Estação 0G", List.of(
                        node("o1", 1, "1º Satélite", "Lançar 1º Satélite Científico", "blank_data_drive", 14, 50, true, List.of("t8"),
                                "Sondas não tripuladas validam a telemetria orbital antes de grandes construções.",
                                "Desbloqueia: Coleta de dados orbitais + Drives de Dados",
                                List.of(
                                        CheckItem.item("Craftar Drive de Dados em Branco", "blank_data_drive", 1, true),
                                        CheckItem.research("Pesquisar Efemérides Lunares", ResearchCatalog.EARTH_LUNAR_EPHEMERIS, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.EARTH_LUNAR_EPHEMERIS.toString(), "Ver Pesquisa ›"),
                        node("o2", 1, "Telemetria", "Analisador de Telemetria", "telemetry_analyzer", 34, 28, false, List.of("o1"),
                                "Decodifique dados de voo e sensores orbitais em Pontos de Ciência (SP) reais.",
                                "Marco FLIGHT_TELEMETRY_ANALYZED + ciência orbital",
                                List.of(
                                        CheckItem.item("Construir Analisador de Telemetria", "telemetry_analyzer", 1, true),
                                        CheckItem.milestone("Analisar 1º Drive de Telemetria", ResearchMilestone.FLIGHT_TELEMETRY_ANALYZED, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.INTERPLANETARY_SCIENCE_NETWORK.toString(), "Ver Pesquisa ›"),
                        node("o3", 1, "CommNet", "Rede de Relés CommNet", "research_data_link", 34, 72, false, List.of("o1"),
                                "Conectar relés orbitais multiplica todos os ganhos de ciência em +20% por relé!",
                                "Marco COMMNET_RELAY_LOCKED (+20% SP por relé)",
                                List.of(
                                        CheckItem.item("Instalar Link de Dados CommNet", "research_data_link", 1, true),
                                        CheckItem.milestone("Ativar Relé CommNet", ResearchMilestone.COMMNET_RELAY_LOCKED, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.INTERPLANETARY_SCIENCE_NETWORK.toString(), "Ver CommNet ›"),
                        node("o4", 1, "RCS SAFER", "Mochila Propulsora EVA RCS (SAFER)", "eva_rcs_thruster_pack", 53, 50, false, List.of("o2", "o3"),
                                "Em 0.0G você não pode andar: a mochila SAFER permite manobrar livremente no espaço.",
                                "Desbloqueia: Voo livre em 0G (WASD + Espaço/Shift + freio Z)",
                                List.of(
                                        CheckItem.item("Craftar Mochila Propulsora EVA RCS", "eva_rcs_thruster_pack", 1, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.EARTH_VACUUM_SEALING.toString(), "Ver Pesquisa ›"),
                        node("o5", 1, "Estação 0G", "Implantar Estação Espacial Orbital", "station_core_module", 71, 50, true, List.of("o4"),
                                "Sua própria Estação na Órbita da Terra funciona como laboratório 0G e apoio lunar.",
                                "Novo Brinquedo: Estação Espacial Própria + Docagem",
                                List.of(
                                        CheckItem.item("Craftar Módulo Núcleo de Estação", "station_core_module", 1, true),
                                        CheckItem.item("Craftar Porta de Docagem", "docking_port", 1, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_AIRLOCK.toString(), "Ver Airlock 3D ›"),
                        node("o6", 1, "Airlock", "Pressurizar Estação (Airlock + Selador)", "air_lock_controller", 87, 28, false, List.of("o5"),
                                "Crie salas respiráveis dentro da Estação para trabalhar sem gastar tanques de O2.",
                                "Desbloqueia: Base orbital hermética segura",
                                List.of(
                                        CheckItem.item("Controlador + 8× Moldura de Airlock", "air_lock_controller", 1, true),
                                        CheckItem.item("Selador de Oxigênio", "oxygen_sealer", 1, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_AIRLOCK.toString(), "Ver Airlock 3D ›"),
                        node("o7", 1, "Câmara 0G", "Laboratório em Microgravidade (0G)", "zero_g_research_chamber", 87, 72, true, List.of("o5"),
                                "Experimentos em gravidade zero reais certificam o salto para o pouso lunar!",
                                "Marco ZERO_G_LEVITATION_CERTIFIED -> Fase 3: A Lua!",
                                List.of(
                                        CheckItem.item("Instalar Câmara de Pesquisa 0G", "zero_g_research_chamber", 1, true),
                                        CheckItem.milestone("Certificar Levitação 0G", ResearchMilestone.ZERO_G_LEVITATION_CERTIFIED, true)
                                ), ActionTarget.ATLAS_PLANET, "moon", "Ver Lua no Atlas ›")
                ));

        // STAGE 2: A LUA (8 missions)
        addStage("moon", 2, "FASE 3", "A Lua", "Lua", "moon", ManualCatalog.ENTRY_ATLAS_MOON, 0.37F, 0.65F,
                "1º Pouso, Noite -180°C & Sondas", List.of(
                        node("m1", 2, "Pouso Lunar", "1º Pouso Tripulado na Lua", "moon_turf", 14, 50, true, List.of("o7"),
                                "Pouse suavemente em 0.17G e garanta combustível de retorno + Paraquedas Orbital.",
                                "Desbloqueia: Exploração da superfície lunar",
                                List.of(
                                        CheckItem.item("Coletar Solo Lunar (Moon Turf)", "moon_turf", 1, true)
                                ), ActionTarget.ATLAS_PLANET, "moon", "Ver Lua no Atlas ›"),
                        node("m2", 2, "Frio -180°C", "Sobreviver à Noite Lunar (-180°C)", "thermal_padding_chestpiece", 32, 20, false, List.of("m1"),
                                "A noite/sombra lunar cai para -180°C e congela o Traje EVA T1 (-120°C)!",
                                "Desbloqueia: Exploração noturna segura + Base Lunar",
                                List.of(
                                        CheckItem.item("Forro Térmico / Regulador Mk1", "thermal_padding_chestpiece", 1, true),
                                        CheckItem.item("Selador de Oxigênio", "oxygen_sealer", 1, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_AIRLOCK.toString(), "Ver Airlock 3D ›"),
                        node("m3", 2, "Meteoros", "Caça a Meteoros (Ferro Meteórico)", "raw_meteoric_iron", 32, 50, false, List.of("m1"),
                                "Meteoros caídos fornecem Ferro Meteórico para Chapas Pesadas T2 e Lente Sensora.",
                                "Desbloqueia: Ferro Meteórico Comprimido + Chapa T2",
                                List.of(
                                        CheckItem.item("Coletar Ferro Meteórico Bruto", "raw_meteoric_iron", 4, true),
                                        CheckItem.item("Prensar Chapa Pesada Tier 2", "tier_2_heavy_duty_plate", 2, false)
                                ), ActionTarget.ATLAS_PLANET, "moon", "Ver Lua no Atlas ›"),
                        node("m4", 2, "Safira/Oliv.", "Minerar Safira Lunar & Olivina", "lunar_sapphire", 32, 80, false, List.of("m1"),
                                "Safira (Y 4..36) fabrica lentes/espelhos ópticos; Olivina produz Vidro Refratário.",
                                "Desbloqueia: Lente Sensora, Espelho de Safira e Vidro de Olivina",
                                List.of(
                                        CheckItem.item("Minerar Safira Lunar (Y 4..36)", "lunar_sapphire", 4, true),
                                        CheckItem.item("Coletar Olivina Lunar", "olivine_shard", 6, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.LUNAR_OLIVINE_OPTICS.toString(), "Ver Pesquisa ›"),
                        node("m5", 2, "Ilmenita", "Ilmenita, Analisador & Infusor Vácuo", "geological_analyzer", 53, 38, false, List.of("m3", "m4"),
                                "Ilmenita lunar rende seu 1º Titânio e He-3; o Infusor opera no vácuo.",
                                "Marco LUNAR_HE3_SPECTRUM + Infusor Metalúrgico a Vácuo",
                                List.of(
                                        CheckItem.item("Construir Analisador Geológico", "geological_analyzer", 1, true),
                                        CheckItem.item("Construir Infusor a Vácuo", "vacuum_metallurgic_infuser", 1, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.LUNAR_VACUUM_METALLURGY.toString(), "Ver Pesquisa ›"),
                        node("m6", 2, "Rover Lunar", "Montar Rover Lunar Modular", "buggy", 53, 72, false, List.of("m3"),
                                "Cruzar crateras a pé gasta muito O2: monte seu primeiro veículo na Bancada de Chassi!",
                                "Novo Brinquedo: Rover / Buggy Lunar Elétrico",
                                List.of(
                                        CheckItem.item("Construir Bancada de Veículos", "vehicle_part_fabricator", 1, false),
                                        CheckItem.item("Montar Buggy / Rover Lunar", "buggy", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_LAUNCH_PAD.toString(), "Ver Oficina 3D ›"),
                        node("m7", 2, "Mapear Marte", "Observatório Lunar: Mapear Marte", "sapphire_cassegrain_mirror", 72, 38, true, List.of("m5"),
                                "No vácuo lunar sem nuvens, o Telescópio com Espelho de Safira enxerga Marte e Vênus!",
                                "Marco MARS_OBSERVED + Atlas de Marte liberado",
                                List.of(
                                        CheckItem.item("Craftar Espelho Cassegrain de Safira", "sapphire_cassegrain_mirror", 1, true),
                                        CheckItem.milestone("Mapear Marte no Céu Profundo", ResearchMilestone.MARS_OBSERVED, true)
                                ), ActionTarget.ATLAS_PLANET, "mars", "Ver Marte no Atlas ›"),
                        node("m8", 2, "Sonda Marte", "Enviar Sonda & Eletrólise Polar", "electrolytic_separator", 87, 52, true, List.of("m7", "m6"),
                                "Processe Gelo Denso e desbloqueie Levantamento de Céu Profundo antes de ir a Marte!",
                                "Desbloqueia Fase 4: Marte (+ Fobos & Deimos)",
                                List.of(
                                        CheckItem.item("Construir Separador Eletrolítico", "electrolytic_separator", 1, false),
                                        CheckItem.research("Pesquisar Levantamento de Céu Profundo", ResearchCatalog.LUNAR_DEEP_SKY_SURVEY, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.LUNAR_DEEP_SKY_SURVEY.toString(), "Ver Pesquisa ›")
                ));

        // STAGE 3: MARTE (8 missions)
        addStage("mars", 3, "FASE 4", "Marte", "Marte", "mars", ManualCatalog.ENTRY_ATLAS_MARS, 0.49F, 0.33F,
                "ISRU Sabatier, Desh & Helicóptero", List.of(
                        node("ma1", 3, "Pouso Marte", "Pouso em Marte & Posto Avançado", "mars_surface_rock", 14, 50, true, List.of("m8"),
                                "Marte tem 0.38G, 95% CO2 e noites de -100°C. Estabeleça uma base pressurizada.",
                                "Desbloqueia: Exploração marciana contínua",
                                List.of(
                                        CheckItem.item("Coletar Rocha Superficial de Marte", "mars_surface_rock", 1, true)
                                ), ActionTarget.ATLAS_PLANET, "mars", "Ver Marte no Atlas ›"),
                        node("ma2", 3, "Minerar Desh", "Minerar Desh (Y -32..36)", "raw_desh", 33, 26, false, List.of("ma1"),
                                "O Desh é o metal-chave da Era 3: fabrica Tecido Isotérmico, Válvulas e Chapas T3.",
                                "Desbloqueia: Desh Comprimido + Chapa Pesada T3",
                                List.of(
                                        CheckItem.item("Minerar Desh Bruto em Marte", "raw_desh", 12, true),
                                        CheckItem.item("Prensar Desh Comprimido", "compressed_desh", 8, false)
                                ), ActionTarget.ATLAS_PLANET, "mars", "Ver Marte no Atlas ›"),
                        node("ma3", 3, "Capturar CO2", "Fracionador Atmosférico (CO2)", "atmospheric_fractionator", 33, 74, false, List.of("ma1"),
                                "Marte não tem petróleo! Extraia CO2 direto da atmosfera para alimentar a química ISRU.",
                                "Desbloqueia: Suprimento infinito de CO2 marciano",
                                List.of(
                                        CheckItem.item("Construir Fracionador Atmosférico", "atmospheric_fractionator", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_SABATIER.toString(), "Ver Cadeia Sabatier ›"),
                        node("ma4", 3, "Traje T2", "Traje Crio-Térmico (Tier 2)", "isothermal_desh_chestplate", 53, 26, false, List.of("ma2"),
                                "Protege de -220°C até +280°C (15 atm, 55% rad) — obrigatório para Asteroides!",
                                "Desbloqueia: Sobrevivência criogênica extrema",
                                List.of(
                                        CheckItem.research("Pesquisar Elastômeros de Desh", ResearchCatalog.MARTIAN_DESH_ELASTOMERS, true),
                                        CheckItem.item("Forjar Peitoral Isotérmico de Desh", "isothermal_desh_chestplate", 1, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.MARTIAN_DESH_ELASTOMERS.toString(), "Ver Pesquisa ›"),
                        node("ma5", 3, "Sabatier ISRU", "Reator Sabatier: Methalox Infinito", "sabatier_chemical_reactor", 53, 74, true, List.of("ma2", "ma3"),
                                "Converte CO2 + Hidrogênio em Metano líquido e Água — independência total da Terra!",
                                "Desbloqueia: Combustível Methalox local em larga escala",
                                List.of(
                                        CheckItem.item("Construir Reator Químico Sabatier", "sabatier_chemical_reactor", 1, true),
                                        CheckItem.research("Pesquisar ISRU Sabatier Marciano", ResearchCatalog.MARTIAN_SABATIER_ISRU, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_SABATIER.toString(), "Ver Cadeia Sabatier ›"),
                        node("ma6", 3, "Heli & IA", "Helicóptero Coaxial & Núcleo de IA", "vehicle_ai_core", 71, 26, false, List.of("ma4"),
                                "O ar fino de Marte permite rotores coaxiais e rovers autônomos com Núcleo de IA!",
                                "Novo Brinquedo: Helicóptero Marciano + Rover 6×6 Autônomo",
                                List.of(
                                        CheckItem.item("Craftar Núcleo de IA de Veículo", "vehicle_ai_core", 1, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_LAUNCH_PAD.toString(), "Ver Oficina 3D ›"),
                        node("ma7", 3, "Mapear Externo", "Telescópio: Mapear Sistema Externo", "observatory_telescope", 71, 74, false, List.of("ma5"),
                                "Revele Júpiter, Saturno, Urano e Netuno no Atlas Estelar!",
                                "Marco OUTER_PLANET_OBSERVED + Dados dos Gigantes",
                                List.of(
                                        CheckItem.milestone("Observar Planeta Externo", ResearchMilestone.OUTER_PLANET_OBSERVED, true)
                                ), ActionTarget.ATLAS_PLANET, "jupiter", "Ver Júpiter no Atlas ›"),
                        node("ma8", 3, "Raptor & Luas", "Motor Raptor + Fobos/Deimos", "tier_3_heavy_duty_plate", 88, 50, true, List.of("ma5", "ma6", "ma7"),
                                "Motores Methalox pesados liberam Fobos, Deimos e o Cinturão de Asteroides!",
                                "Desbloqueia Fase 5: Cinturão de Asteroides (0G)",
                                List.of(
                                        CheckItem.research("Desbloquear Motores Methalox Pesados", ResearchCatalog.METHALOX_HEAVY_ENGINES, true),
                                        CheckItem.item("Prensar Chapa Pesada Tier 3", "tier_3_heavy_duty_plate", 4, false)
                                ), ActionTarget.ATLAS_PLANET, "asteroids", "Ver Asteroides ›")
                ));

        // STAGE 4: ASTEROIDES 0G (7 missions)
        addStage("asteroid", 4, "FASE 5", "Asteroides", "Aster.", "asteroid", ManualCatalog.ENTRY_ATLAS_ASTEROIDS, 0.60F, 0.67F,
                "Mineração 0G, Compósitos & Astro Miner", List.of(
                        node("a1", 4, "Chegada 0G", "Chegada ao Cinturão de Asteroides (0G)", "grapple", 14, 50, true, List.of("ma8"),
                                "Asteroides flutuam no vácuo -180°C em 0.0G. Use Traje T2 + Gancho + RCS SAFER.",
                                "Desbloqueia: Prospecção de asteroides C, S e M",
                                List.of(
                                        CheckItem.item("Equipar Gancho Grapple", "grapple", 1, true)
                                ), ActionTarget.ATLAS_PLANET, "asteroids", "Ver Asteroides ›"),
                        node("a2", 4, "Titânio 0G", "Mineração Industrial de Titânio", "raw_titanium", 33, 28, false, List.of("a1"),
                                "Asteroides tipo M possuem enormes veios de Ilmenita para cascos ultraleves (-25% massa).",
                                "Desbloqueia: Titânio Comprimido em escala industrial",
                                List.of(
                                        CheckItem.item("Coletar Titânio Bruto", "raw_titanium", 16, true),
                                        CheckItem.item("Prensar Titânio Comprimido", "compressed_titanium", 8, false)
                                ), ActionTarget.ATLAS_PLANET, "asteroids", "Ver Asteroides ›"),
                        node("a3", 4, "Gelo & LH2", "Gelo Denso & Câmara Criogênica", "dense_ice", 33, 72, false, List.of("a1"),
                                "Liquefazer Hidrogênio e Oxigênio prepara o salto para propulsão Hydrolox.",
                                "Desbloqueia: Propelente Criogênico Hydrolox",
                                List.of(
                                        CheckItem.item("Coletar Gelo Denso em Asteroides", "dense_ice", 16, false),
                                        CheckItem.item("Construir Câmara Criogênica", "cryogenic_chamber", 1, false)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_MULTIBLOCK_CRYO.toString(), "Ver Câmara 3D ›"),
                        node("a4", 4, "Gravidade 1G", "Normalizador de Gravidade (Estação)", "gravity_normalizer", 53, 28, false, List.of("a2"),
                                "Com Titânio + Bobinas Supercondutoras, adicione gravidade artificial à sua Estação!",
                                "Novo Brinquedo: Gravidade Artificial regulável na Estação",
                                List.of(
                                        CheckItem.item("Craftar Normalizador de Gravidade", "gravity_normalizer", 1, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.ZERO_G_SUPERCONDUCTORS_NB3SN.toString(), "Ver Pesquisa ›"),
                        node("a5", 4, "Autoclave TPS", "Autoclave: Carbono, TPS & SOFI", "composite_autoclave", 53, 72, true, List.of("a2", "a3"),
                                "Vênus (+464°C) e Mercúrio (+430°C) derretem cascos comuns sem Telha TPS e SOFI!",
                                "Desbloqueia: Escudos Térmicos TPS + Isolamento SOFI",
                                List.of(
                                        CheckItem.item("Construir Autoclave de Compósitos", "composite_autoclave", 1, true),
                                        CheckItem.research("Pesquisar Carbono & SOFI 0G", ResearchCatalog.ZERO_G_CARBON_SOFI, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.ZERO_G_CARBON_SOFI.toString(), "Ver Pesquisa ›"),
                        node("a6", 4, "Astro Miner", "Lançar o Astro Miner Autônomo", "astro_miner_base", 72, 38, true, List.of("a2", "a5"),
                                "Automatize a escavação de asteroides com laser autônomo enquanto planeja Vênus!",
                                "Novo Brinquedo: Astro Miner Autônomo a Laser",
                                List.of(
                                        CheckItem.item("Esquema do Astro Miner", "astro_miner_schematic", 1, true),
                                        CheckItem.item("Base de Docagem Astro Miner", "astro_miner_base", 1, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.ASTEROID_SMELTING_REFINERY.toString(), "Ver Pesquisa ›"),
                        node("a7", 4, "Sonda Vênus", "Compósitos & Preparação Sistema Interno", "compressed_titanium", 87, 58, true, List.of("a5", "a6"),
                                "Finalize compósitos de Titânio antes de encarar os 92 atm ácidos de Vênus!",
                                "Desbloqueia Fase 6: Mercúrio & Vênus",
                                List.of(
                                        CheckItem.research("Pesquisar Compósitos de Titânio", ResearchCatalog.ASTEROID_TITANIUM_COMPOSITES, true)
                                ), ActionTarget.ATLAS_PLANET, "venus", "Ver Vênus no Atlas ›")
                ));

        // STAGE 5: MERCÚRIO & VÊNUS (8 missions)
        addStage("venus", 4, "FASE 6", "Mercúrio & Vênus", "Vênus", "venus", ManualCatalog.ENTRY_ATLAS_VENUS, 0.71F, 0.33F,
                "Energia RTG Nuclear, 92 atm & Ácido", List.of(
                        node("v1", 5, "Sist. Interno", "Chegada ao Sistema Interno", "thermal_tile_tps", 13, 50, true, List.of("a7"),
                                "Dois mundos extremos em paralelo: Mercúrio dá RTG nuclear; Vênus dá Chumbo e ácido.",
                                "Abre 2 ramos paralelos: Mercúrio (RTG) e Vênus (92 atm)",
                                List.of(
                                        CheckItem.item("Telhas Ablativas TPS preparadas", "thermal_tile_tps", 4, true)
                                ), ActionTarget.ATLAS_PLANET, "venus", "Ver Vênus no Atlas ›"),
                        node("v2", 5, "Mercúrio Tório", "Mercúrio: Solar 6.67× & Tório", "mercury_sulfide_ore", 34, 24, false, List.of("v1"),
                                "Trabalhe na sombra das crateras (+430°C no sol!) para minerar Sulfeto de Tório.",
                                "Desbloqueia: Painel Solar Avançado + Sulfeto de Tório",
                                List.of(
                                        CheckItem.item("Minerar Sulfeto de Tório (Mercúrio)", "mercury_sulfide_ore", 8, true)
                                ), ActionTarget.ATLAS_PLANET, "mercury", "Ver Mercúrio ›"),
                        node("v3", 5, "RTG & NERVA", "Centrífuga -> Bateria Atômica & NERVA", "isotopic_centrifuge", 60, 24, true, List.of("v2"),
                                "A luz solar cai para 3.7% em Júpiter! RTG Nuclear + NERVA são a chave do sistema externo.",
                                "Chave do Sistema Externo: RTG Nuclear + Motor NERVA",
                                List.of(
                                        CheckItem.item("Construir Centrífuga Isotópica", "isotopic_centrifuge", 1, true),
                                        CheckItem.research("Pesquisar Isótopos de Tório (Mercúrio)", ResearchCatalog.MERCURY_THORIUM_ISOTOPES, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.MERCURY_THORIUM_ISOTOPES.toString(), "Ver Pesquisa ›"),
                        node("v4", 5, "Traje T3", "Traje Hiperbárico (Tier 3) & Galena", "raw_lead", 31, 74, false, List.of("v1"),
                                "Vênus esmaga tudo com 92 atm, +464°C e ácido H2SO4! Só o Traje T3 resiste.",
                                "Desbloqueia: Sobrevivência na superfície de Vênus",
                                List.of(
                                        CheckItem.research("Pesquisar Cascos Hiperbáricos Vênus", ResearchCatalog.VENUS_HYPERBARIC_HULLS, true),
                                        CheckItem.item("Minerar Galena / Chumbo em Vênus", "raw_lead", 8, true)
                                ), ActionTarget.ATLAS_PLANET, "venus", "Ver Vênus no Atlas ›"),
                        node("v5", 5, "Reforma Casco", "Bancada de Reforma: Revestimento Chumbo", "aero_refurbishment_bench", 50, 54, false, List.of("v4"),
                                "A chuva ácida corrói foguetes na plataforma. Aplique blindagem de Chumbo na Bancada!",
                                "Desbloqueia: Proteção Anti-Ácido & Reparo 100% de Peças",
                                List.of(
                                        CheckItem.item("Construir Bancada de Reforma", "aero_refurbishment_bench", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_PART_WEAR_MAINTENANCE.toString(), "Ver Reforma ›"),
                        node("v6", 5, "92 atm / Geo", "Certificar 92 atm & Geotermal", "geothermal_generator", 50, 83, false, List.of("v4"),
                                "Aproveite os gêiseres vulcânicos de Vênus para energia constante sob as nuvens.",
                                "Marco VENUS_92ATM_CERTIFIED + Energia Geotermal",
                                List.of(
                                        CheckItem.milestone("Certificar 92 atm em Vênus", ResearchMilestone.VENUS_92ATM_CERTIFIED, true),
                                        CheckItem.item("Construir Gerador Geotermal", "geothermal_generator", 1, false)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.VENUS_ACID_LEACHING.toString(), "Ver Pesquisa ›"),
                        node("v7", 5, "Lixiviação 3×", "Planta de Lixiviação Ácida (3× Minérios)", "chemical_leaching_plant", 70, 72, false, List.of("v5", "v6"),
                                "Use Ácido Sulfúrico de Vênus para multiplicar minérios raros em 2×–3×!",
                                "Desbloqueia: Multiplicação Industrial 3× + Urânio extra",
                                List.of(
                                        CheckItem.item("Construir Planta de Lixiviação Química", "chemical_leaching_plant", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_ACID_LEACHING.toString(), "Ver Fluxo Ácido ›"),
                        node("v8", 5, "Sonda Júpiter", "Efemérides Externas & Partida a Júpiter", "atomic_battery", 88, 48, true, List.of("v3", "v7"),
                                "Com RTG + NERVA + proteção térmica, parta para o gigante Júpiter!",
                                "Desbloqueia Fase 7: Júpiter & Saturno",
                                List.of(
                                        CheckItem.item("Craftar Bateria Atômica RTG", "atomic_battery", 1, true),
                                        CheckItem.research("Pesquisar Efemérides Externas", ResearchCatalog.OUTER_SYSTEM_EPHEMERIS, true)
                                ), ActionTarget.ATLAS_PLANET, "jupiter", "Ver Júpiter ›")
                ));

        // STAGE 6: JÚPITER & SATURNO (8 missions)
        addStage("saturn", 5, "FASE 7", "Júpiter & Saturno", "Gigantes", "saturn", ManualCatalog.ENTRY_ATLAS_SATURN, 0.81F, 0.66F,
                "Radiação 500 mSv/h, Titã & Fusão He-3", List.of(
                        node("j1", 6, "Base Calisto", "Base Segura em Calisto (0.01 mSv/h)", "research_data_link", 13, 50, true, List.of("v8"),
                                "Júpiter (25 mSv/h) e Io (500 mSv/h) matam rápido. Calisto é segura e tem Gelo Denso!",
                                "Desbloqueia: Base Joviana segura + Relé CommNet Externo",
                                List.of(
                                        CheckItem.item("Instalar Link CommNet Joviano", "research_data_link", 1, false)
                                ), ActionTarget.ATLAS_PLANET, "callisto", "Ver Calisto ›"),
                        node("j2", 6, "Io: Paládio", "Expedição a Io/Ganimedes: Paládio", "raw_palladium", 31, 28, false, List.of("j1"),
                                "Enfrente alta radiação com Escudo + Anti-Rad para extrair o Paládio catalisador!",
                                "Chave de Sobrevivência: Paládio Comprimido",
                                List.of(
                                        CheckItem.item("Minerar Paládio em Io / Ganimedes", "raw_palladium", 8, true)
                                ), ActionTarget.ATLAS_PLANET, "io", "Ver Io no Atlas ›"),
                        node("j3", 6, "Traje Mk.IV", "Traje Mk.IV (T4) & Controlador de Escudo", "shield_controller", 50, 28, true, List.of("j2"),
                                "Só Traje Mk.IV (500 atm, 98% rad, -270°C) + Escudo aguentam núcleos abissais e Tritão!",
                                "Desbloqueia: Proteção Suprema do Sistema Solar",
                                List.of(
                                        CheckItem.item("Craftar Controlador de Escudo", "shield_controller", 1, true),
                                        CheckItem.research("Pesquisar Habitats Blindados", ResearchCatalog.RADIATION_SHIELDED_HABITATS, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.RADIATION_SHIELDED_HABITATS.toString(), "Ver Pesquisa ›"),
                        node("j4", 6, "Núcleo Júpiter", "Mergulho em Júpiter (Hidrogênio Metálico)", "metallic_hydrogen_cell", 70, 24, false, List.of("j3"),
                                "Com Escudo ligado, desça da chegada aerostática ao núcleo (Y -60..-20) em 2.36G!",
                                "Desbloqueia: Célula de Hidrogênio Metálico (+60% tanque)",
                                List.of(
                                        CheckItem.item("Obter Célula de Hidrogênio Metálico", "metallic_hydrogen_cell", 4, false)
                                ), ActionTarget.ATLAS_PLANET, "jupiter", "Ver Júpiter ›"),
                        node("j5", 6, "Titã Avião", "Aviação em Titã & Magnésio (-55% massa)", "raw_magnesium", 34, 74, false, List.of("j1"),
                                "Titã tem 1.45 atm densa e 0 radiação — voe aviões/VTOL e minere Magnésio ultraleve!",
                                "Novo Brinquedo: Voo em Titã + Superestrutura de Magnésio",
                                List.of(
                                        CheckItem.item("Minerar Magnésio em Titã / Encélado", "raw_magnesium", 12, true)
                                ), ActionTarget.ATLAS_PLANET, "titan", "Ver Titã ›"),
                        node("j6", 6, "Saturno He-3", "Colheita de Hélio-3 (3.5×) em Saturno", "helium3_cell", 53, 74, false, List.of("j3", "j5"),
                                "O manto de Saturno rende 3.5× mais Hélio-3 — combustível limpo para a Era da Fusão!",
                                "Desbloqueia: Suprimento industrial de Cápsulas He-3",
                                List.of(
                                        CheckItem.research("Pesquisar Colheita de Hélio-3", ResearchCatalog.SATURN_HELIUM3_HARVESTING, true),
                                        CheckItem.item("Obter Cápsulas de Hélio-3", "helium3_cell", 4, true)
                                ), ActionTarget.ATLAS_PLANET, "saturn", "Ver Saturno ›"),
                        node("j7", 6, "Célula Fusão", "Sintetizador de Células de Fusão D-3He", "fusion_cell_synthesizer", 71, 70, false, List.of("j6"),
                                "Encapsule Deutério + Hélio-3 em células de 1M gJ que alimentam foguetes sem sol!",
                                "Desbloqueia: Célula de Fusão He-3 (Reator de Bordo)",
                                List.of(
                                        CheckItem.item("Construir Sintetizador de Células", "fusion_cell_synthesizer", 1, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_HELIUM3_FUSION.toString(), "Ver Fluxo Fusão ›"),
                        node("j8", 6, "Reator Fusão", "Acender o Reator de Fusão D-3He (3×3×3)", "helium3_fusion_reactor", 88, 50, true, List.of("j4", "j7"),
                                "2.500–5.000 gJ/t limpos e propulsão Direct Fusion Drive para os mundos gelados finais!",
                                "Desbloqueia Fase 8: Urano, Netuno & Motor DFD Fusão",
                                List.of(
                                        CheckItem.item("Montar Reator de Fusão Hélio-3", "helium3_fusion_reactor", 1, true),
                                        CheckItem.research("Pesquisar Fusão MHD Aneutrônica", ResearchCatalog.ZERO_G_ANEUTRONIC_MHD_FUSION, true)
                                ), ActionTarget.WORKSHOP, ManualCatalog.ENTRY_CHAIN_HELIUM3_FUSION.toString(), "Ver Cadeia Fusão ›")
                ));

        // STAGE 7: URANO & NETUNO (6 missions)
        addStage("neptune", 6, "FASE 8", "Urano & Netuno", "Netuno", "neptune", ManualCatalog.ENTRY_ATLAS_NEPTUNE, 0.91F, 0.37F,
                "Frio -238°C, Lonsdaleíta & VASIMR", List.of(
                        node("u1", 7, "Sist. Urano", "Chegada ao Sistema de Urano (49 K)", "uranus_diamond_bearing_rock", 16, 50, true, List.of("j8"),
                                "A 19 AU do Sol, tudo depende de Fusão He-3 e Traje Mk.IV contra o frio abissal.",
                                "Desbloqueia: Exploração de Urano, Titânia e Oberon",
                                List.of(
                                        CheckItem.item("Explorar Titânia / Urano", "uranus_diamond_bearing_rock", 1, false)
                                ), ActionTarget.ATLAS_PLANET, "uranus", "Ver Urano ›"),
                        node("u2", 7, "Lonsdaleíta", "Titânia & Urano: Lonsdaleíta & Urânio", "lonsdaleite_gem", 39, 28, false, List.of("u1"),
                                "Diamantes hexagonais Lonsdaleíta garantem 4.5× resistência à pressão e +2200 K!",
                                "Desbloqueia: Casco de Lonsdaleíta + Pressão Extrema",
                                List.of(
                                        CheckItem.item("Obter Gemas de Lonsdaleíta", "lonsdaleite_gem", 8, true),
                                        CheckItem.research("Pesquisar Pressão Lonsdaleíta", ResearchCatalog.URANUS_LONSDALEITE_PRESSURE, true)
                                ), ActionTarget.ATLAS_PLANET, "titania", "Ver Titânia ›"),
                        node("u3", 7, "Tritão -238°C", "Sobreviver a Tritão (-238°C)", "triton_xenon_clathrate_ore", 39, 72, false, List.of("u1"),
                                "O mundo mais frio do mod! Colete Gelo Superiônico e Clatrato de Xenônio.",
                                "Desbloqueia: Propelente Xenônio Líquido + Gelo Superiônico",
                                List.of(
                                        CheckItem.item("Minerar Clatrato de Xenônio (Tritão)", "triton_xenon_clathrate_ore", 8, true)
                                ), ActionTarget.ATLAS_PLANET, "triton", "Ver Tritão ›"),
                        node("u4", 7, "Xenônio COPV", "Refinar Xenônio Líquido (COPV)", "isotopic_centrifuge", 64, 72, false, List.of("u3"),
                                "Centrifugue Clatrato de Xenônio para alimentar motores elétricos de alto Isp.",
                                "Desbloqueia: Tanque Xenônio COPV + Motor de Íons",
                                List.of(
                                        CheckItem.item("Centrifugar Clatrato -> Gás Xenônio", "isotopic_centrifuge", 1, true)
                                ), ActionTarget.ATLAS_PLANET, "triton", "Ver Tritão ›"),
                        node("u5", 7, "Núcleo Netuno", "Núcleo Abissal de Netuno", "superionic_ice_crystal", 64, 28, false, List.of("u2", "u3"),
                                "Desça com Escudo Ativo sob ventos supersônicos para colher Gelo Superiônico!",
                                "Desbloqueia: Confinamento Magnético (+2800K, +35% empuxo)",
                                List.of(
                                        CheckItem.item("Obter Cristais de Gelo Superiônico", "superionic_ice_crystal", 8, true)
                                ), ActionTarget.ATLAS_PLANET, "neptune", "Ver Netuno ›"),
                        node("u6", 7, "VASIMR Final", "Nave Definitiva VASIMR (3200s Isp)", "helium_dilution_cryostat", 87, 50, true, List.of("u4", "u5"),
                                "O auge absoluto da engenharia do Sistema Solar — pronto para addons interestelares!",
                                "VITÓRIA DO SISTEMA SOLAR: Motor VASIMR + Casco Lonsdaleíta",
                                List.of(
                                        CheckItem.research("Pesquisar Magnetoplasma VASIMR", ResearchCatalog.NEPTUNE_SUPERIONIC_MAGNETOPLASMA, true),
                                        CheckItem.item("Craftar Criostato de Diluição Hélio", "helium_dilution_cryostat", 1, true)
                                ), ActionTarget.RESEARCH_NODE, ResearchCatalog.NEPTUNE_SUPERIONIC_MAGNETOPLASMA.toString(), "Ver Pesquisa Final ›")
                ));
    }

    private ManualProgressionCatalog() {
    }

    private static void addStage(
            String id, int era, String code, String label, String shortLabel, String planetVisualId,
            ResourceLocation atlasEntryId, float solarX, float solarY, String twist, List<MissionNode> nodes
    ) {
        STAGES.add(new PlanetStage(id, era, code, label, shortLabel, planetVisualId, atlasEntryId, solarX, solarY, twist, List.copyOf(nodes)));
        for (MissionNode n : nodes) {
            NODE_BY_ID.put(n.id(), n);
        }
    }

    private static MissionNode node(
            String id, int stageIdx, String shortLabel, String title, String iconItemPath,
            int gx, int gy, boolean major, List<String> reqs, String whyGate, String unlocksToy,
            List<CheckItem> checklist, ActionTarget target, String actionArg, String actionLabel
    ) {
        return new MissionNode(
                id, stageIdx, shortLabel, title, Constant.id(iconItemPath),
                gx, gy, major, List.copyOf(reqs), whyGate, unlocksToy, List.copyOf(checklist),
                target, actionArg, actionLabel
        );
    }

    public static @NotNull List<PlanetStage> stages() {
        return Collections.unmodifiableList(STAGES);
    }

    public static @Nullable MissionNode nodeById(@Nullable String id) {
        return id == null ? null : NODE_BY_ID.get(id);
    }

    public static @NotNull List<MissionNode> allNodes() {
        return List.copyOf(NODE_BY_ID.values());
    }

    public static int totalMissionCount() {
        return NODE_BY_ID.size();
    }
}
