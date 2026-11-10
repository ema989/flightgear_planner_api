package com.example.flightgear_planner_api.air_data.entities;

import java.util.Objects;

import com.example.flightgear_planner_api.air_data.enums.MapPointType;

public class Ndb extends NavAid {

	private String frequency;
	private int range;

	public Ndb(String id, String name, Coordinates coordinates, int elevation, String frequency, int range) {
		super(id, name, coordinates, elevation);

		Objects.requireNonNull(frequency, "frequency can't be null");

		if (frequency.isBlank())
			throw new IllegalArgumentException("frequency can't be blank");
		if (range <= 0)
			throw new IllegalArgumentException("range can't be negative or zero");

		this.frequency = frequency;
		this.range = range;
	}

	public String getFrequency() {
		return frequency;
	}

	public int getRange() {
		return range;
	}

	@Override
	public MapPointType getMapPointType() {
		return MapPointType.NAV_AID;
	}

	@Override
	public NavAidType getNavAidType() {
		return NavAidType.NDB;
	}

}
