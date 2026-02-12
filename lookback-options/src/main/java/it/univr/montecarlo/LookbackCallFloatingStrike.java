package it.univr.montecarlo;

import net.finmath.exception.CalculationException;
import net.finmath.montecarlo.assetderivativevaluation.AssetModelMonteCarloSimulationModel;
import net.finmath.stochastic.RandomVariable;
import net.finmath.montecarlo.assetderivativevaluation.products.AbstractAssetMonteCarloProduct;

/**
 * This class implements the valuation of a lookback call option with floating strike.
 * Payoff: (X_T - m_T)^+ where m_T is the minimum price reached up to maturity T.
 * 
 * The implementation handles both continuous and discrete monitoring:
 * - Continuous: monitoring dates coincide with simulation discretization times
 * - Discrete: monitoring at specified dates only
 */
public class LookbackCallFloatingStrike extends AbstractAssetMonteCarloProduct {
    
    private final double maturity;
    private final double[] monitoringDates; // null for continuous monitoring
    private final int underlyingIndex;
    
    /**
     * Constructor for continuously monitored lookback call with floating strike.
     * In this case, monitoring occurs at all discretization times of the simulation.
     * 
     * @param maturity The maturity T of the option
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    public LookbackCallFloatingStrike(double maturity, int underlyingIndex) {
        this.maturity = maturity;
        this.monitoringDates = null; // null indicates continuous monitoring
        this.underlyingIndex = underlyingIndex;
    }
    
    /**
     * Constructor for discretely monitored lookback call with floating strike.
     * Monitoring occurs only at the specified dates.
     * 
     * @param maturity The maturity T of the option
     * @param monitoringDates Array of monitoring dates (must include maturity)
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    public LookbackCallFloatingStrike(double maturity, double[] monitoringDates, int underlyingIndex) {
        this.maturity = maturity;
        this.monitoringDates = monitoringDates.clone();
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
        double[] simulationTimes = model.getTimeDiscretization().getAsDoubleArray();
        
        RandomVariable minimum;
        
        if (monitoringDates == null) {
            // CONTINUOUS MONITORING CASE
            // The minimum is computed over all discretization times up to maturity
            minimum = computeContinuousMinimum(model, simulationTimes);
        } else {
            // DISCRETE MONITORING CASE
            // The minimum is computed only at the specified monitoring dates
            minimum = computeDiscreteMinimum(model);
        }
        
        // Get the underlying value at maturity X_T
        RandomVariable underlyingAtMaturity = model.getAssetValue(maturity, underlyingIndex);
        
        // Compute the value of payoff: (X_T - m_T)^+
        RandomVariable values = underlyingAtMaturity.sub(minimum).floor(0.0);
        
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
     * Computes the running minimum for continuously monitored option.
     * The minimum is taken over all simulation discretization times up to maturity.
     */
    private RandomVariable computeContinuousMinimum(AssetModelMonteCarloSimulationModel model, 
                                                     double[] simulationTimes) throws CalculationException {
        
        RandomVariable minimum = null;
        
        // Iterate through all discretization times up to maturity
        for (double time : simulationTimes) {
            if (time > maturity + 1e-10) {
                break; // Stop when we exceed maturity
            }
            
            // Get the underlying value at this time
            RandomVariable underlyingAtTime = model.getAssetValue(time, underlyingIndex);
            
            // Update the minimum
            if (minimum == null) {
                minimum = underlyingAtTime;
            } else {
                minimum = minimum.cap(underlyingAtTime); // element-wise minimum
            }
        }
        
        return minimum;
    }
    
    /**
     * Computes the minimum for discretely monitored option.
     * The minimum is taken only at the specified monitoring dates.
     */
    private RandomVariable computeDiscreteMinimum(AssetModelMonteCarloSimulationModel model) 
            throws CalculationException {
        
        RandomVariable minimum = null;
        
        // Iterate through monitoring dates
        for (double monitoringDate : monitoringDates) {
            // Get the underlying value at this monitoring date
            RandomVariable underlyingAtMonitoring = model.getAssetValue(monitoringDate, underlyingIndex);
            
            // Update the minimum
            if (minimum == null) {
                minimum = underlyingAtMonitoring;
            } else {
                minimum = minimum.cap(underlyingAtMonitoring); // element-wise minimum
            }
        }
        
        return minimum;
    }
    
    /**
     * Returns a string representation of the option.
     */
    @Override
    public String toString() {
        String monitoringType = (monitoringDates == null) ? "Continuous" : "Discrete";
        return "LookbackCallFloatingStrike [maturity=" + maturity + 
               ", monitoring=" + monitoringType + 
               ", underlyingIndex=" + underlyingIndex + "]";
    }
}