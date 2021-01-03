package com.softwares.bannari.whatstouch.Utils;

public enum SortEnum {
    TODAY(0);

    int sort;

    SortEnum(int sort) {
        this.sort = sort;
    }

    public static SortEnum getSortEnum(int sort) {
        switch (sort) {
            case 0:
                return SortEnum.TODAY;
        }
        return SortEnum.TODAY;
    }
}
