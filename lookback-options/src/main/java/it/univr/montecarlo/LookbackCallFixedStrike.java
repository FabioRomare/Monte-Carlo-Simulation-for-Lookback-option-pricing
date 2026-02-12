package it.univr.montecarlo;

import net.finmath.exception.CalculationException;
import net.finmath.montecarlo.assetderivativevaluation.AssetModelMonteCarloSimulationModel;
import net.finmath.stochastic.RandomVariable;
import net.finmath.time.TimeDiscretization;
import net.finmath.time.TimeDiscretizationFromArray;
import net.finmath.montecarlo.assetderivativevaluation.products.AbstractAssetMonteCarloProduct;
import java.util.Arrays;

/**
 * This class implements the valuation of a lookback call option with fixed strike.
 * Payoff: (M_T - K)^+ where M_T is the maximum price reached up to maturity T.
 * 
 * The implementation handles both continuous and discrete monitoring:
 * - Continuous: monitoring dates coincide with simulation discretization times
 * - Discrete: monitoring at specified dates only
 */
public class LookbackCallFixedStrike extends AbstractAssetMonteCarloProduct {
    
    private final double maturity;
    private final double strike;
    private final double[] monitoringDates; // null for continuous monitoring
    private final int underlyingIndex;
    
    /**
     * Constructor for continuously monitored lookback call with fixed strike.
     * In this case, monitoring occurs at all discretization times of the simulation.
     * 
     * @param maturity The maturity T of the option
     * @param strike The fixed strike K
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    
    public LookbackCallFixedStrike(double maturity, double strike, int underlyingIndex) {
        this.maturity = maturity;
        this.strike = strike;
        this.monitoringDates = null; // null indicates continuous monitoring
        this.underlyingIndex = underlyingIndex;
    }
    
    /**
     * Constructor for discretely monitored lookback call with fixed strike.
     * Monitoring occurs only at the specified dates.
     * 
     * @param maturity The maturity T of the option
     * @param strike The fixed strike K
     * @param monitoringDates Array of monitoring dates (must include maturity)
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    public LookbackCallFixedStrike(double maturity, double strike, double[] monitoringDates, int underlyingIndex) {
        this.maturity = maturity;
        this.strike = strike;
        this.monitoringDates = monitoringDates;
        this.underlyingIndex = underlyingIndex;
        
        // Verify that maturity is in the monitoring dates
        boolean containsMaturity = false;
        for (double date : monitoringDates) {
            if (Math.abs(date - maturity) < 1e-10) {
                containsMaturity = true;
                break;
            }
        }
        if (!containsMaturity) {
            throw new IllegalArgumentException("Monitoring dates must include maturity");
        }
    }
    
    @Override
    public RandomVariable getValue(double evaluationTime, AssetModelMonteCarloSimulationModel model) 
            throws CalculationException {
        
        // Get the time discretization from the model
    	TimeDiscretization time = model.getTimeDiscretization();
        double[] simulationTimes = time.getAsDoubleArray();
        
        
        RandomVariable maximum;
        
        if (monitoringDates == null) {
            // CONTINUOUS MONITORING CASE
            // The maximum is computed over all discretization times up to maturity
            maximum = computeContinuousMaximum(model,simulationTimes);
        } else {
            // DISCRETE MONITORING CASE
            // The maximum is computed only at the specified monitoring dates
            maximum = computeDiscreteMaximum(model);
        }
        
        // Compute the value of payoff: (M_T - K)^+
        RandomVariable values = maximum.sub(strike).floor(0.0);
        
       
     // Discounting...
     		final RandomVariable numeraireAtMaturity	= model.getNumeraire(maturity);
     		final RandomVariable monteCarloWeights		= model.getMonteCarloWeights(maturity);
     		values = values.div(numeraireAtMaturity).mult(monteCarloWeights);

     		// ...to evaluation time.
     		final RandomVariable	numeraireAtEvalTime			= model.getNumeraire(evaluationTime);
     		final RandomVariable	monteCarloWeightsAtEvalTime	= model.getMonteCarloWeights(evaluationTime);
     		values = values.mult(numeraireAtEvalTime).div(monteCarloWeightsAtEvalTime);
        
        return values;
    }
    
    /**
     * Computes the running maximum for continuously monitored option.
     * The maximum is taken over all simulation discretization times up to maturity.
     */
    private RandomVariable computeContinuousMaximum(AssetModelMonteCarloSimulationModel model, 
                                                     double[] simulationTimes) throws CalculationException {
        
        RandomVariable maximum = null;
        
        // Iterate through all discretization times up to maturity
        for (double time : simulationTimes) {
            if (time > maturity + 1e-10) {
                break; // Stop when we exceed maturity
            }
            
            // Get the underlying value at this time
            RandomVariable underlyingAtTime = model.getAssetValue(time, underlyingIndex);
            
            // Update the maximum
            if (maximum == null) {
                maximum = underlyingAtTime;
            } else {
                maximum = maximum.floor(underlyingAtTime); // element-wise maximum (restituisce il valore piu alto dell'underlyng)
            }
        }
        
        return maximum;
    }
    
    /**
     * Computes the maximum for discretely monitored option.
     * The maximum is taken only at the specified monitoring dates.
     */
    private RandomVariable computeDiscreteMaximum(AssetModelMonteCarloSimulationModel model) 
            throws CalculationException {
        
        RandomVariable maximum = null;
        
        // Iterate through monitoring dates
        for (double monitoringDate : monitoringDates) {
            // Get the underlying value at this monitoring date
            RandomVariable underlyingAtMonitoring = model.getAssetValue(monitoringDate, underlyingIndex);
            
            // Update the maximum
            if (maximum == null) {
                maximum = underlyingAtMonitoring;
            } else {
                maximum = maximum.floor(underlyingAtMonitoring); // element-wise maximum
            }
        }
        
        return maximum;
    }
    
    /**
     * Returns a string representation of the option.
     */
    @Override
    public String toString() {
        String monitoringType = (monitoringDates == null) ? "Continuous" : "Discrete";
        return "LookbackCallFixedStrike [maturity=" + maturity + 
               ", strike=" + strike + 
               ", monitoring=" + monitoringType + 
               ", underlyingIndex=" + underlyingIndex + "]";
    }
}