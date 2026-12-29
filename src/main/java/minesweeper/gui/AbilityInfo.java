package minesweeper.gui;

import minesweeper.protocol.dto.AbilityType;

public enum AbilityInfo {
    FOG(AbilityType.FOG, "Туман", 1, 4, "Скрывает числа в области 4x4 соперника на 5 с"),
    FREEZE(AbilityType.FREEZE, "Заморозка", 1, 4, "Соперник не может открывать область 4x4 5 с"),
    BLOCK(AbilityType.BLOCK, "Блок", 1, 8, "Запрещает открытие и флажки в области 8x8 на 2 с"),
    STUN(AbilityType.STUN, "Оглушение", 2, 0, "Соперник не может действовать 3 с"),
    COUNTER(AbilityType.COUNTER, "Контратака", 1, 0, "Снимает с вас последний эффект соперника");

    public final AbilityType type;
    public final String title;
    public final int cost;
    public final int areaSize;
    public final String description;

    AbilityInfo(AbilityType type, String title, int cost, int areaSize, String description) {
        this.type = type;
        this.title = title;
        this.cost = cost;
        this.areaSize = areaSize;
        this.description = description;
    }
}