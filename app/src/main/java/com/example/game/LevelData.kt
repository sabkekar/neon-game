package com.example.game

/**
 * Tile legend:
 *   # = solid block       ^ = spikes         o = energy core (coin)
 *   E = patrolling enemy  F = flying enemy   C = checkpoint
 *   P = player start      X = exit portal    M = moving platform
 *   B = spring pad        D = crumble block  L = timed blinking laser
 *   K = Boss Drone (Level 8 & Level 15!)
 *
 * Anti-bypass rule: Row 14 (bottom) is NEVER a continuous floor across gaps!
 * Open voids (' ') drop into the plasma abyss below, forcing players over obstacles.
 */
data class LevelDefinition(
    val number: Int,          // 1..16 (16 = Secret Star Vault!)
    val nameEn: String,
    val nameFa: String,
    val parTimeSec: Float,
    val accentColorArgb: Long,
    val world: Int = 1,       // 1 = Cyber City, 2 = Plasma Core, 3 = Star Vault
    val theme: WorldTheme = WorldTheme.CYBER_CITY,
    val isSecret: Boolean = false,
    val map: List<String>
) {
    val doubleJumpEnabled: Boolean get() = number >= GameConfig.DOUBLE_JUMP_UNLOCK_LEVEL
    val dashEnabled: Boolean get() = number >= GameConfig.DASH_UNLOCK_LEVEL
}

object LevelData {
    val levels: List<LevelDefinition> = listOf(
        // ═════════════════════ WORLD 1: CYBER CITY (1–8) ═════════════════════
        LevelDefinition(
            1, "Boot Sector", "بخش آغازین", 24f, 0xFF00F0FF, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "##########################################",
                "#                                        #",
                "#                                        #",
                "#                                        #",
                "#                                        #",
                "#                         o              #",
                "#              o         ###             #",
                "#        o    ###                 o      #",
                "#       ###          o           ###     #",
                "#                    ###                 #",
                "#  P           o            C          X #",
                "######  #####  ###  ###  ######  #########",
                "#    #  #   #  #         #    #  #       #",
                "#    #  #   #  #         #    #  #       #",
                "#    #  #   #  #         #    #  #       #"
            )
        ),
        LevelDefinition(
            2, "Pulse Bridge", "پل پالس", 28f, 0xFF39FFB0, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "##############################################",
                "#                                            #",
                "#                                            #",
                "#                                            #",
                "#                                    o  o    #",
                "#                          o        ######   #",
                "#               o         ###                #",
                "#         o    ###                           #",
                "#  P     ###          C                o     #",
                "#####  ^            #####   M         ###  X #",
                "##### ###   E   B   #        o   ###  ### ####",
                "#         ######### #       ###           #  #",
                "#                   #                     #  #",
                "#                   #                     #  #",
                "#                   #                     #  #"
            )
        ),
        LevelDefinition(
            3, "Double Spark", "پرش دوبل", 32f, 0xFFFF2EC4, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "################################################",
                "#                                              #",
                "#                                              #",
                "#                       o  o                   #",
                "#                      ######                  #",
                "#             o                     o     o    #",
                "#            ###                   ###   ###   #",
                "#       o              F     C                 #",
                "#      ###         ######  #####               #",
                "#  P                      #                    #",
                "#####        o            #       M        o X #",
                "#          DD###  ^   E   #              #######",
                "#     ##  ##     ### #### #   ^     E    #     #",
                "#                         #  ###  ###### #     #",
                "#                         #              #     #"
            )
        ),
        LevelDefinition(
            4, "Hover Grid", "شبکه معلق", 35f, 0xFF9F5CFF, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "##################################################",
                "#                                                #",
                "#                                                #",
                "#               o   o                            #",
                "#              #######              o   o        #",
                "#                                  #######       #",
                "#         o     F             F              o   #",
                "#        ###          C                    ####  #",
                "#  P              ########            M          #",
                "#####  M                  DD#                  X #",
                "#             ^                    ^         #####",
                "#       E  B ###   E       ^      ###   E    #   #",
                "#     #####       ####    ###         #####  #   #",
                "#                                            #   #",
                "#                                            #   #"
            )
        ),
        LevelDefinition(
            5, "Volt Shaft", "تونل ولتاژ", 38f, 0xFFFFC845, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "##################################################",
                "#                                                #",
                "#                                                #",
                "#          o  o                  o               #",
                "#         ######                ###     o   o    #",
                "#                      o               #######   #",
                "#      ###         F  ###                        #",
                "#            o                C     F  L       X #",
                "#  P        ###     L      ######             ####",
                "#####  ^         E   ^     #         M        #  #",
                "#     DDD     ###### ##    #   ^           E  #  #",
                "#                          #  ###  ##    #####   #",
                "#   ^                      #       ##            #",
                "#  ###                     #                     #",
                "#                          #                     #"
            )
        ),
        LevelDefinition(
            6, "Synth Canyon", "دره سینت", 42f, 0xFFAEFF3E, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "######################################################",
                "#                                                    #",
                "#                                                    #",
                "#                                      o   o         #",
                "#                 o   o               #######        #",
                "#                #######    F                        #",
                "#      o               L                        o    #",
                "#     ###                     C        L      ####   #",
                "#  P           M            #####      F             #",
                "#####     o         ^   E                 M        X #",
                "#        DDD       ### ####     ^                  ###",
                "#    ^       B F               ###   E        ^    # #",
                "#   ###     ######                  ####     ###   # #",
                "#                                                  # #",
                "#                                                  # #"
            )
        ),
        LevelDefinition(
            7, "Red Circuit", "مدار سرخ", 45f, 0xFFFF4B6E, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "########################################################",
                "#                                                      #",
                "#                                                      #",
                "#            o                         o   o           #",
                "#           ###      o     o          #######          #",
                "#                   ###   ###    F                     #",
                "#     o         F         L                       o    #",
                "#    ###                     C          L       ####   #",
                "#  P        M             ######    M      F           #",
                "#####  ^         E   ^    #               ^          X #",
                "#     DDD      #### ###   #     o   E    ###       #####",
                "#          ^              #    DDD ####      ^     #   #",
                "#    E  B ###   ^   E     #  ^              ###    #   #",
                "#  #####       ### #####  # ###                    #   #",
                "#                         #                        #   #"
            )
        ),
        LevelDefinition(
            8, "Core Apex", "اوج هسته", 55f, 0xFF00F0FF, 1, WorldTheme.CYBER_CITY,
            map = listOf(
                "########################################################",
                "#                                                      #",
                "#                                                      #",
                "#                o                        o            #",
                "#                                                      #",
                "#                                    o         o       #",
                "#        o                          ###       ###      #",
                "#       ###          C                 K               #",
                "#  P               #####                               #",
                "#####  M     ^             B                 B       X #",
                "#           ###          #####   DDD       #####   #####",
                "#                 E                                #   #",
                "#     ###   L   #####                              #   #",
                "#                                                  #   #",
                "#                                                  #   #"
            )
        ),

        // ═════════════════════ WORLD 2: PLASMA CORE (9–15) ═══════════════════
        LevelDefinition(
            9, "Wall Spire", "برج دیواری", 36f, 0xFFFF2EC4, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "################################################",
                "#                                              #",
                "#        #   #             o  o                #",
                "#        # o #            ######       #   #   #",
                "#        #   #                         # o #   #",
                "#        #   #     F         C         #   #   #",
                "#        #   #             #####       #   # X #",
                "#        #   #    ###                      #####",
                "#  P     #   #        L      DDD   B           #",
                "#####  ###   ###                 #####         #",
                "#                      E   ^                   #",
                "#          B         ###### ##          E      #",
                "#        #####                       ######    #",
                "#                                              #",
                "#                                              #"
            )
        ),
        LevelDefinition(
            10, "Laser Hive", "کندوی لیزر", 38f, 0xFFFF5E88, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "##################################################",
                "#                                                #",
                "#                                                #",
                "#             o      o                           #",
                "#            ###    ###       L      o   o       #",
                "#                                   #######      #",
                "#     L           L           C                  #",
                "#                             ###                #",
                "#  P      M             DDD         M    F     X #",
                "#####          E   ^                        ######",
                "#       ^     ### ###   B         ^     E   #    #",
                "#      ###             ####      ###  ##### #    #",
                "#                                           #    #",
                "#                                           #    #",
                "#                                           #    #"
            )
        ),
        LevelDefinition(
            11, "Crumble Rush", "عبور لرزان", 40f, 0xFFFFC845, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "####################################################",
                "#                                                  #",
                "#                                                  #",
                "#                 o    o                           #",
                "#                DDD  DDD            o    o        #",
                "#                                   ###  ###       #",
                "#      o      F                C                   #",
                "#     DDD                    #####      F          #",
                "#  P       B       M                     DDD     X #",
                "#####    #####            DDD   ^             ######",
                "#                  E           ###   B   E    #    #",
                "#     ^         ######              ### ####  #    #",
                "#    ###                                      #    #",
                "#                                             #    #",
                "#                                             #    #"
            )
        ),
        LevelDefinition(
            12, "Sky Chasm", "شکاف آسمان", 42f, 0xFFAEFF3E, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "######################################################",
                "#                                                    #",
                "#                 o                     o            #",
                "#                ###                   ###           #",
                "#        F                    F              F       #",
                "#                                                    #",
                "#   o              M    C         L             o    #",
                "#  ###                #####                    ###   #",
                "#  P        M                      M                 #",
                "#####   ^       DDD    ^     B           DDD       X #",
                "#      ###            ###  #####                  ####",
                "#            E                          E         #  #",
                "#          #####                      #####       #  #",
                "#                                                 #  #",
                "#                                                 #  #"
            )
        ),
        LevelDefinition(
            13, "Pulse Tower", "برج پلاسما", 44f, 0xFFB078FF, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "######################################################",
                "#                                                    #",
                "#      #   #         o   o        #   #              #",
                "#      # o #        #######       # o #     o   o    #",
                "#      #   #   L                  #   #    #######   #",
                "#      #   #             C        #   #              #",
                "#      #   #           #####      #   #      F       #",
                "#      #   #    B                 #   #            X #",
                "#  P   #   #  #####      DDD   M  #   #          #####",
                "#####  #   #                      #   #    DDD       #",
                "#                  ^   E                           B #",
                "#      ^          ### ####                 ^     #####",
                "#     ###                                 ###        #",
                "#                                                    #",
                "#                                                    #"
            )
        ),
        LevelDefinition(
            14, "Reactor Gauntlet", "راهروی راکتور", 48f, 0xFFFF4B6E, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "########################################################",
                "#                                                      #",
                "#          o                        o                  #",
                "#         ###       F              ###       F         #",
                "#              L          L             L              #",
                "#                           C                          #",
                "#     o          M        #####                M    o  #",
                "#    ###                                           ### #",
                "#  P      B    DDD   ^             DDD   B           X #",
                "#####   #####       ###   E             ###       ######",
                "#                       #####   ^            E    #    #",
                "#   ^    F                     ###         #####  #    #",
                "#  ###                                            #    #",
                "#                                                 #    #",
                "#                                                 #    #"
            )
        ),
        LevelDefinition(
            15, "Omega Core", "هسته امگا", 60f, 0xFFFF2EC4, 2, WorldTheme.PLASMA_CORE,
            map = listOf(
                "##########################################################",
                "#                                                        #",
                "#                                                        #",
                "#             o                         o                #",
                "#                            o                           #",
                "#                                     ###     o    o     #",
                "#       o        L                   L       ###  ###    #",
                "#      ###            C                   K              #",
                "#  P                #####                                #",
                "#####   M     ^             B      DDD       B         X #",
                "#            ###          #####            #####     #####",
                "#                 E                                  #   #",
                "#     ###   F   #####                E               #   #",
                "#                                  #####             #   #",
                "#                                                    #   #"
            )
        ),

        // ═════════════════════ SECRET LEVEL 16: STAR VAULT ═══════════════════
        LevelDefinition(
            16, "Star Vault", "خزانه ستاره", 46f, 0xFFFFC845, 3, WorldTheme.STAR_VAULT, isSecret = true,
            map = listOf(
                "########################################################",
                "#                                                      #",
                "#           o  o             o  o           o  o       #",
                "#          ######           ######         ######      #",
                "#                 #   #                                #",
                "#     o           # o #    F     o                     #",
                "#    ###      L   #   #         DDD        L   F    o  #",
                "#                 #   #     C                      ### #",
                "#  P      B       #   #   #####      M                 #",
                "#####   #####               ^     B       DDD        X #",
                "#               DDD   E    ###  #####              #####",
                "#     ^    M        #####                 ^        #   #",
                "#    ###        ^                        ###    ^  #   #",
                "#              ###                             ### #   #",
                "#                                                  #   #"
            )
        )
    )
}
