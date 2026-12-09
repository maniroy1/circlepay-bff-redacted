package com.tapup.user_bff.repository.custom;

import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

@Component
@Slf4j
public class CustomRepository<T> {

    public Specification<T> dynamicFilter(Map<String, Object> params, Class genericClass) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            List<String> fieldsList = new ArrayList<>();

            for(Field field : genericClass.getDeclaredFields()) {
                fieldsList.add(field.getName());
            }

            for(Field field : genericClass.getSuperclass().getDeclaredFields()) {
                fieldsList.add(field.getName());
            }


            addStringPredicates(root, criteriaBuilder, predicates, params,
                    fieldsList);

            // Education level filters

//            if(genericClass.getName().equals(Candidate.class.getName())) {
//                addEducationPredicates(root, query, criteriaBuilder, predicates, params);
//                addExperiencePredicates(root, query, criteriaBuilder, predicates, params);
//            }
//
//            if(genericClass.getName().equals(Job.class.getName())) {
//                addJobSkillsPredicate(root, query, criteriaBuilder, predicates, params);
//                addJobCtcComponentPredicate(root, query, criteriaBuilder, predicates, params);
//            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void addStringPredicates(Root<T> root,
                                     CriteriaBuilder criteriaBuilder,
                                     List<Predicate> predicates,
                                     Map<String, Object> params,
                                     List<String> fields) {
        for (String field : fields) {

            if (params.containsKey(field)) {
                if (Boolean.class.equals(root.get(field).getJavaType())) {
                    String paramValue = (String) params.get(field);
                    Boolean booleanValue = Boolean.valueOf(paramValue);

                    predicates.add(criteriaBuilder.equal(root.get(field), booleanValue));
                } else {
                    predicates.add(criteriaBuilder.equal(root.get(field), params.get(field)));
                }
            }

            if (params.containsKey(field + ".like")) {
                String paramValue = (String) params.get(field + ".like");
                predicates.add(criteriaBuilder.like(root.get(field), "%" + paramValue + "%"));
            }

            if (params.containsKey(field + ".notnull")) {
                String paramValue = (String) params.get(field + ".notnull");
                Boolean booleanValue = Boolean.valueOf(paramValue);
                if(booleanValue.equals(Boolean.TRUE))
                    predicates.add(criteriaBuilder.isNotNull(root.get(field)));
                else if(booleanValue.equals(Boolean.FALSE))
                    predicates.add(criteriaBuilder.isNull(root.get(field)));
            }

            if (params.containsKey(field + ".in")) {
                String paramValue = (String) params.get(field + ".in");
                List<String> valuesList = Arrays.asList(paramValue.split(","));

                CriteriaBuilder.In<String> inClause = criteriaBuilder.in(root.get(field));
                valuesList.forEach(inClause::value);
                predicates.add(inClause);
            }

            if (params.containsKey(field + ".not.in")) {
                String paramValue = (String) params.get(field + ".not.in");
                List<String> valuesList = Arrays.asList(paramValue.split(","));

                CriteriaBuilder.In<String> inClause = criteriaBuilder.in(root.get(field));
                valuesList.forEach(inClause::value);
                predicates.add(criteriaBuilder.not(inClause));
            }

            if (params.containsKey(field + ".eq")) {
                String paramValue = (String) params.get(field + ".eq");
                Object value;
                if (String.class.equals(root.get(field).getJavaType())) {
                    value = paramValue;
                } else {
                    value = convertToAppropriateType(paramValue, root.get(field).getJavaType());
                }

                Predicate eqPredicate = criteriaBuilder.equal(root.get(field), value);
                predicates.add(eqPredicate);
            }

            if (params.containsKey(field + ".neq")) {
                String paramValue = (String) params.get(field + ".neq");
                Object value;
                if (String.class.equals(root.get(field).getJavaType())) {
                    value = paramValue;
                } else {
                    value = convertToAppropriateType(paramValue, root.get(field).getJavaType());
                }

                Predicate notNullPredicate = criteriaBuilder.isNotNull(root.get(field));
                Predicate neqPredicate = criteriaBuilder.notEqual(root.get(field), value);
                Predicate combinedPredicate = criteriaBuilder.and(notNullPredicate, neqPredicate);
                predicates.add(combinedPredicate);
            }

            if (params.containsKey(field + ".gte")) {
                String paramValue = (String) params.get(field + ".gte");
                Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, root.get(field).getJavaType());

                Predicate gtePredicate = criteriaBuilder.greaterThanOrEqualTo(root.get(field), value);
                predicates.add(gtePredicate);
            }

            if (params.containsKey(field + ".lte")) {
                String paramValue = (String) params.get(field +  ".lte");
                Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, root.get(field).getJavaType());

                Predicate ltePredicate = criteriaBuilder.lessThanOrEqualTo(root.get(field), value);
                predicates.add(ltePredicate);
            }

            if (params.containsKey(field + ".gte")) {
                String paramValue = (String) params.get(field + ".gte");
                Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, root.get(field).getJavaType());

                Predicate gtePredicate = criteriaBuilder.greaterThanOrEqualTo(root.get(field), value);
                predicates.add(gtePredicate);
            }

            if (params.containsKey("updatedAt.lte")) {
                String paramValue = (String) params.get("updatedAt.lte");
                Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, root.get(field).getJavaType());

                Predicate ltePredicate = criteriaBuilder.lessThanOrEqualTo(root.get(field), value);
                predicates.add(ltePredicate);
            }

        }
    }

//    private void addEducationPredicates(Root<T> root,
//                                        CriteriaQuery<?> query,
//                                        CriteriaBuilder criteriaBuilder,
//                                        List<Predicate> predicates,
//                                        Map<String, Object> params) {
//        // String[] educationFields = {"collegeName", "collegeTier", "degree", "marks", "ugPg"};
//
//        List<String> educationFieldsList = new ArrayList<>();
//
//        for(Field field : CandidateEducation.class.getDeclaredFields()) {
//            educationFieldsList.add(field.getName());
//        }
//
//        boolean hasEducationFilter = false;
//
//        for (String field : educationFieldsList) {
//            if (params.containsKey("education." + field) ||
//                    params.containsKey("education." + field + ".in") ||
//                    params.containsKey("education." + field + ".not.in")) {
//                hasEducationFilter = true;
//                break;
//            }
//        }
//
//        if (hasEducationFilter) {
//            Join<Candidate, CandidateEducation> educationJoin = root.join("candidateEducations", JoinType.LEFT);
//
//            for (String field : educationFieldsList) {
//                String paramKey = "education." + field;
//
//                //exact match
//                if (params.containsKey(paramKey)) {
//                    predicates.add(criteriaBuilder.equal(
//                            educationJoin.get(field),
//                            params.get(paramKey)
//                    ));
//                }
//
//
//                if (params.containsKey(paramKey + ".in")) {
//                    String paramValue = (String) params.get(paramKey + ".in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(educationJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(inClause);
//                }
//
//                // Not in clause
//                if (params.containsKey(paramKey + ".not_in")) {
//                    String paramValue = (String) params.get(paramKey + ".not_in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(educationJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(criteriaBuilder.not(inClause));
//                }
//
//            }
//
//            // Date range for education
//            addDateRangePredicates(educationJoin, criteriaBuilder, predicates, params,
//                    "startDate", "endDate", "education.");
//        }
//    }

//    private void addExperiencePredicates(Root<T> root,
//                                         CriteriaQuery<?> query,
//                                         CriteriaBuilder criteriaBuilder,
//                                         List<Predicate> predicates,
//                                         Map<String, Object> params) {
//        List<String> experienceFields = new ArrayList<>();
//
//        for(Field field : CandidateExperience.class.getDeclaredFields()) {
//            experienceFields.add(field.getName());
//        }
//
//        boolean hasExperienceFilter = false;
//
//        for (String field : experienceFields) {
//            if (params.containsKey("experience." + field) ||
//                    params.containsKey("experience." + field + ".in") ||
//                    params.containsKey("experience." + field + ".not.in")) {
//                hasExperienceFilter = true;
//                break;
//            }
//        }
//
//        if (hasExperienceFilter) {
//            Join<Candidate, CandidateExperience> experienceJoin = root.join("candidateExperiences", JoinType.LEFT);
//
//            for (String field : experienceFields) {
//                String paramKey = "experience." + field;
//
//                // Exact match
//                if (params.containsKey(paramKey)) {
//                    predicates.add(criteriaBuilder.equal(
//                            experienceJoin.get(field),
//                            params.get(paramKey)
//                    ));
//                }
//
//                if (params.containsKey(paramKey + ".in")) {
//                    String paramValue = (String) params.get(paramKey + ".in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(experienceJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(inClause);
//                }
//
//                if (params.containsKey(paramKey + ".not_in")) {
//                    String paramValue = (String) params.get(paramKey + ".not_in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(experienceJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(criteriaBuilder.not(inClause));
//                }
//
//            }
//
//            if (params.containsKey("experience.timeSpentInMonths")) {
//                predicates.add(criteriaBuilder.equal(
//                        experienceJoin.get("timeSpentInMonths"),
//                        params.get("experience.timeSpentInMonths")
//                ));
//            }
//
//            addDateRangePredicates(experienceJoin, criteriaBuilder, predicates, params,
//                    "startDate", "endDate", "experience.");
//        }
//    }


//    private void addJobSkillsPredicate(Root<T> root,
//                                       CriteriaQuery<?> query,
//                                       CriteriaBuilder criteriaBuilder,
//                                       List<Predicate> predicates,
//                                       Map<String, Object> params) {
//
//        List<String> jobSkillsFieldList = new ArrayList<>();
//
//        for(Field field : JobSkill.class.getDeclaredFields()) {
//            jobSkillsFieldList.add(field.getName());
//        }
//
//        boolean hasEducationFilter = false;
//
//        for (String field : jobSkillsFieldList) {
//            if (params.containsKey("jobSkill." + field) ||
//                    params.containsKey("jobSkill." + field + ".in") ||
//                    params.containsKey("jobSkill." + field + ".not.in")) {
//                hasEducationFilter = true;
//                break;
//            }
//        }
//
//        if (hasEducationFilter) {
//            Join<Job, JobSkill> jobJobSkillJoin = root.join("jobSkills", JoinType.LEFT);
//
//            for (String field : jobSkillsFieldList) {
//                String paramKey = "jobSkill." + field;
//
//                //exact match
//                if (params.containsKey(paramKey)) {
//                    predicates.add(criteriaBuilder.equal(
//                            jobJobSkillJoin.get(field),
//                            params.get(paramKey)
//                    ));
//                }
//
//
//                if (params.containsKey(paramKey + ".in")) {
//                    String paramValue = (String) params.get(paramKey + ".in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(jobJobSkillJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(inClause);
//                }
//
//                // Not in clause
//                if (params.containsKey(paramKey + ".not_in")) {
//                    String paramValue = (String) params.get(paramKey + ".not_in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(jobJobSkillJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(criteriaBuilder.not(inClause));
//                }
//
//            }
//
//            // Date range for education
//            addDateRangePredicates(jobJobSkillJoin, criteriaBuilder, predicates, params,
//                    "startDate", "endDate", "jobSkill.");
//        }
//    }


//    private void addJobCtcComponentPredicate(Root<T> root,
//                                             CriteriaQuery<?> query,
//                                             CriteriaBuilder criteriaBuilder,
//                                             List<Predicate> predicates,
//                                             Map<String, Object> params) {
//
//        List<String> jobCtcComponentFieldList = new ArrayList<>();
//        Map<String, Class<?>> fieldTypeMap = new HashMap<>();
//
//        for(Field field : JobCtcComponent.class.getDeclaredFields()) {
//            jobCtcComponentFieldList.add(field.getName());
//            fieldTypeMap.put(field.getName(), field.getType());
//        }
//
//        boolean hasEducationFilter = false;
//
//        for (String field : jobCtcComponentFieldList) {
//            if (params.containsKey("jobCtc." + field) ||
//                    params.containsKey("jobCtc." + field + ".in") ||
//                    params.containsKey("jobCtc." + field + ".not.in") ||
//                    params.containsKey("jobCtc." + field + ".gte") ||
//                    params.containsKey("jobCtc." + field + ".lte")) {
//                hasEducationFilter = true;
//                break;
//            }
//        }
//
//        if (hasEducationFilter) {
//            Join<Job, JobCtcComponent> jobJobCtcComponentJoin = root.join("jobCtcComponents", JoinType.LEFT);
//
//            for (String field : jobCtcComponentFieldList) {
//                String paramKey = "jobCtc." + field;
//
//                //exact match
//                if (params.containsKey(paramKey)) {
//                    predicates.add(criteriaBuilder.equal(
//                            jobJobCtcComponentJoin.get(field),
//                            params.get(paramKey)
//                    ));
//                }
//
//
//                if (params.containsKey(paramKey + ".in")) {
//                    String paramValue = (String) params.get(paramKey + ".in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(jobJobCtcComponentJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(inClause);
//                }
//
//                // Not in clause
//                if (params.containsKey(paramKey + ".not_in")) {
//                    String paramValue = (String) params.get(paramKey + ".not_in");
//                    List<String> valuesList = Arrays.asList(paramValue.split(","));
//
//                    CriteriaBuilder.In<Object> inClause = criteriaBuilder.in(jobJobCtcComponentJoin.get(field));
//                    valuesList.forEach(inClause::value);
//                    predicates.add(criteriaBuilder.not(inClause));
//                }
//
//                if (params.containsKey(paramKey + ".gte")) {
//                    String paramValue = (String) params.get(paramKey + ".gte");
//                    Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, fieldTypeMap.get(field));
//
//                    Predicate gtePredicate = criteriaBuilder.greaterThanOrEqualTo(jobJobCtcComponentJoin.get(field), value);
//                    predicates.add(gtePredicate);
//                }
//
//                if (params.containsKey(paramKey + ".lte")) {
//                    String paramValue = (String) params.get(paramKey + ".lte");
//                    Comparable<Object> value = (Comparable<Object>) convertToAppropriateType(paramValue, fieldTypeMap.get(field));
//
//                    Predicate ltePredicate = criteriaBuilder.lessThanOrEqualTo(jobJobCtcComponentJoin.get(field), value);
//                    predicates.add(ltePredicate);
//                }
//
//
//            }
//
//            // Date range for education
//            addDateRangePredicates(jobJobCtcComponentJoin, criteriaBuilder, predicates, params,
//                    "startDate", "endDate", "jobCtc.");
//        }
//    }



    private static void addDateRangePredicates(Join<?, ?> join,
                                               CriteriaBuilder criteriaBuilder,
                                               List<Predicate> predicates,
                                               Map<String, Object> params,
                                               String startDateField,
                                               String endDateField,
                                               String prefix) {
        // Greater than or equal to start date
        if (params.containsKey(prefix + "startDate.gte")) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                    join.get(startDateField),
                    (LocalDate) params.get(prefix + "startDate.gte")
            ));
        }

        // Less than or equal to start date
        if (params.containsKey(prefix + "startDate.lte")) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(
                    join.get(startDateField),
                    (LocalDate) params.get(prefix + "startDate.lte")
            ));
        }

        // Greater than or equal to end date
        if (params.containsKey(prefix + "endDate.gte")) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                    join.get(endDateField),
                    (LocalDate) params.get(prefix + "endDate.gte")
            ));
        }

        // Less than or equal to end date
        if (params.containsKey(prefix + "endDate.lte")) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(
                    join.get(endDateField),
                    (LocalDate) params.get(prefix + "endDate.lte")
            ));
        }
    }

    private Object convertToAppropriateType(String value, Class<?> fieldType) {
        if (fieldType.equals(Integer.class)) {
            return Integer.valueOf(value);
        } else if (fieldType.equals(Double.class)) {
            return Double.valueOf(value);
        } else if (fieldType.equals(LocalDate.class)) {
            return LocalDate.parse(value);
        }
        // Add more types as needed
        throw new IllegalArgumentException("Unsupported field type: " + fieldType.getName());
    }
}