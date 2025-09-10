package org.commonjava.maven.enforcer.rule;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import javax.inject.Inject;
import javax.inject.Named;

import org.apache.maven.enforcer.rule.api.AbstractEnforcerRule;
import org.apache.maven.enforcer.rule.api.EnforcerRuleException;
import org.apache.maven.model.Dependency;
import org.apache.maven.model.Model;
import org.apache.maven.model.ModelBase;
import org.apache.maven.model.Profile;
import org.apache.maven.project.MavenProject;

@Named("requireManagedDeps")
public class EnforceManagedDepsRule extends AbstractEnforcerRule {
    private boolean checkProfiles = true;

    private boolean failOnViolation = true;

    private String[] regexIgnored = null;
    
    private final MavenProject project;

    @Inject
    public EnforceManagedDepsRule(final MavenProject project) {
        this.project = Objects.requireNonNull(project);
    }

    @Override
    public void execute() throws EnforcerRuleException {

        final Model model = project.getOriginalModel();

        final Set<Dependency> failed = new HashSet<Dependency>();

        getLog().debug("Checking model...");

        check( model, failed);

        if ( checkProfiles )
        {
        	getLog().debug("Checking profiles...");
            final List<Profile> profiles = project.getOriginalModel().getProfiles();
            if ( profiles != null && !profiles.isEmpty() )
            {
                for ( final Profile profile : profiles )
                {
                    check( profile, failed);
                }
            }
        }

        final String message = buildFailureMessage( failed );

        if ( message != null )
        {
            if ( this.failOnViolation )
            {
                throw new EnforcerRuleException( message );
            }
            else
            {
            	getLog().warn( message );
            }
        }
    }

    private String buildFailureMessage( final Set<Dependency> failed )
    {
        if ( failed == null || failed.isEmpty() )
        {
            return null;
        }

        final StringBuilder sb = new StringBuilder();
        sb.append( "The following " )
          .append( failed.size() )
          .append( " dependencies are NOT using a managed version:\n" );

        for ( final Dependency d : failed )
        {
            sb.append( "\n  - " )
              .append( d.getManagementKey() );
        }

        return sb.toString();
    }

    private void check( final ModelBase src, final Set<Dependency> failed)
    {
        final List<Dependency> dependencies = src.getDependencies();
        if ( dependencies != null && !dependencies.isEmpty() )
        {
            for ( final Dependency dependency : dependencies )
            {
            	getLog().debug("Check dependency: " + dependency.getArtifactId() + ", version: " + dependency.getVersion());
                if ( ! checkRegex( dependency) && dependency.getVersion() != null )
                {
                    failed.add( dependency );
                }
            }
        }
    }

    private boolean checkRegex (Dependency dependency)
    {
        boolean result = false;

        if(regexIgnored != null){
            for ( String r : regexIgnored)
            {
                Pattern p = Pattern.compile(r);
                if (p.matcher(dependency.getGroupId()).find() || p.matcher(dependency.getArtifactId()).find()) {
                    result = true;
                    break;
                }
            }
        }
        return result;
    }

    public boolean isCheckProfiles()
    {
        return checkProfiles;
    }

    public void setCheckProfiles( final boolean checkProfiles )
    {
        this.checkProfiles = checkProfiles;
    }

    public boolean isFailOnViolation()
    {
        return failOnViolation;
    }

    public void setFailOnViolation( final boolean failOnViolation )
    {
        this.failOnViolation = failOnViolation;
    }

    public void setRegexIgnored(String[] regexIgnored) {
        this.regexIgnored = regexIgnored;
    }


}
