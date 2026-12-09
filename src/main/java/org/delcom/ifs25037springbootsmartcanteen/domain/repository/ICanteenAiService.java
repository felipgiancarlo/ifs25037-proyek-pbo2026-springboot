package org.delcom.ifs25037springbootsmartcanteen.domain.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;

import java.util.List;

public interface ICanteenAiService {
    List<AiWasteRecommendation> generatePredictionPlan(
            String scenarioPrompt,
            WeatherCondition targetWeather,
            List<WasteRecord> history
    ) throws DomainException;

    String analyzeWasteInsights(
            List<WasteRecord> history,
            WasteSummary summary
    ) throws DomainException;
}
