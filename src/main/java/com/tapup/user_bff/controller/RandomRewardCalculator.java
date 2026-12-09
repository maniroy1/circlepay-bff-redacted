package com.tapup.user_bff.controller;

import java.util.Random;
public class RandomRewardCalculator {
    private double remainingBudget;

    private int remainingUsers;
    private double minReward;
    private double initialMaxReward; // Baseline maximum reward derived from an arithmetic progression.
    private Random random;

    public RandomRewardCalculator(double totalBudget , int totalFlats , double minReward) {

        if (totalBudget < totalFlats * minReward) {
            throw new IllegalArgumentException("Budget insufficient: must cover minReward for all users.");
        }
        this.remainingBudget = totalBudget;
        this.remainingUsers = totalFlats;
        this.minReward = minReward;

// firstReward = (2 * totalBudget / totalFlats) - minReward.
        this.initialMaxReward = (2 * totalBudget / totalFlats) - minReward;
        this.random = new Random();
    }

    public double getNextReward() {
        double maxAllowedByBudget = remainingBudget - (remainingUsers - 1) * minReward;
        double cap = Math.min(initialMaxReward , maxAllowedByBudget);
        if (cap <= minReward) {
            cap = minReward;
        }
        double r = Math.pow(random.nextDouble(), 0.5);

        double reward = minReward + r * (cap - minReward); // Update remaining budget and user count.
        remainingBudget -= reward;
        remainingUsers --;
        return Math.round(reward * 100.0) / 100.0;
    }
    public static void main(String[] args) {
        double totalBudget = 50000;
        int totalFlats = 4000;
        double minReward = 2;
        RandomRewardCalculator calc = new RandomRewardCalculator( totalBudget , totalFlats , minReward);


        double reward1 = calc.getNextReward(); // Reward for 1st user.

        double reward100 = 0;
        for (int i = 1; i < 100; i++) {
            reward100 = calc.getNextReward();
            System.out.println(" i " + i + " reward : " + reward100);
        }

        double reward500 = 0;
        for (int i = 100; i < 500; i++) {
            reward500 = calc.getNextReward();
            System.out.println(" i " + i + " reward : " + reward500);
        }
        double reward1000 = 0;
        for (int i = 500; i < 1000; i++) {
            reward1000 = calc.getNextReward();
            System.out.println(" i " + i + " reward : " + reward1000);
        }

        double reward2000 = 0;
        for (int i = 1500; i < 2000; i++) {
            reward2000 = calc.getNextReward();
            System.out.println(" i " + i + " reward : " + reward2000);
        }

        double reward3500 = 0;
        for (int i = 3000; i < 3500; i++) {
            reward3500 = calc.getNextReward();
            System.out.println(" i " + i + " reward : " + reward3500);
        }

        System.out.println("1st user reward: " + reward1);
        System.out.println("100th user reward: " + reward100);
        System.out.println("500th user reward: " + reward500);
        System.out.println("500th user reward: " + reward1000);
        System.out.println("2000th user reward: " + reward2000);
        System.out.println("3500th user reward: " + reward3500);


    }
}
