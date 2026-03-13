package com.example.flightgear_planner_api.utilities;

import java.util.Objects;

public class PairOfValues<T, U> {

    private final T value_1;
    private final U value_2;

    public PairOfValues(T value_1, U value_2) {
        this.value_1 = value_1;
        this.value_2 = value_2;
    }

    public T getValue_1() {
        return value_1;
    }

    public U getValue_2() {
        return value_2;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;

        PairOfValues<?, ?> that = (PairOfValues<?, ?>) o;
        return Objects.equals(value_1, that.value_1) &&
                Objects.equals(value_2, that.value_2);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value_1, value_2);
    }

    @Override
    public String toString() {
        return "PairOfValues[" +
                "value_1=" + value_1.toString() +
                ", value_2=" + value_2.toString() +
                ']';
    }

}
