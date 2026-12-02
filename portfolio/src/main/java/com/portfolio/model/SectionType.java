package com.portfolio.model;
public enum SectionType {
  ABOUT("About me"), SKILLS("Technical skills"), EXPERIENCE("Work experience"), INTERNSHIP("Internship experience"),
  EDUCATION("Education"), PROJECTS("Projects"), CERTIFICATIONS("Certifications"), ACHIEVEMENTS("Achievements"),
  SERVICES("Services"), SOCIAL("Social media links"), CONTACT("Contact information");
  public final String label;
  SectionType(String l) { label = l; }
  public String getLabel() { return label; }
}
