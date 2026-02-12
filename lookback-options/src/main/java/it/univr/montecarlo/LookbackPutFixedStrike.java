package it.univr.montecarlo;

import net.finmath.exception.CalculationException;
import net.finmath.montecarlo.assetderivativevaluation.AssetModelMonteCarloSimulationModel;
import net.finmath.stochastic.RandomVariable;
import net.finmath.montecarlo.assetderivativevaluation.products.AbstractAssetMonteCarloProduct;

/**
 * This class implements the valuation of a lookback put option with fixed strike.
 * Payoff: (K - m_T)^+ where m_T is the minimum price reached up to maturity T.
 * 
 * The implementation handles both continuous and discrete monitoring:
 * - Continuous: monitoring dates coincide with simulation discretization times
 * - Discrete: monitoring at specified dates only
 */
public class LookbackPutFixedStrike extends AbstractAssetMonteCarloProduct {
    
    private final double maturity;
    private final double strike;
    private final double[] monitoringDates; // null for continuous monitoring
    private final int underlyingIndex;
    
    /**
     * Constructor for continuously monitored lookback put with fixed strike.
     * In this case, monitoring occurs at all discretization times of the simulation.
     * 
     * @param maturity The maturity T of the option
     * @param strike The fixed strike K
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    public LookbackPutFixedStrike(double maturity, double strike, int underlyingIndex) {
        this.maturity = maturity;
        this.strike = strike;
        this.monitoringDates = null; // null indicates continuous monitoring
        this.underlyingIndex = underlyingIndex;
    }
    
    /**
     * Constructor for discretely monitored lookback put with fixed strike.
     * Monitoring occurs only at the specified dates.
     * 
     * @param maturity The maturity T of the option
     * @param strike The fixed strike K
     * @param monitoringDates Array of monitoring dates (must include maturity)
     * @param underlyingIndex The index of the underlying asset (0 for single asset)
     */
    public LookbackPutFixedStrike(double maturity, double strike, double[] monitoringDates, int underlyingIndex) {
        this.maturity = maturity;
        this.strike = strike;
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
        
        // Compute payoff: (K - m_T)^+
        RandomVariable values = minimum.mult(-1.0).add(strike).floor(0.0);
        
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
        return "LookbackPutFixedStrike [maturity=" + maturity + 
               ", strike=" + strike + 
               ", monitoring=" + monitoringType + 
               ", underlyingIndex=" + underlyingIndex + "]";
    }
}