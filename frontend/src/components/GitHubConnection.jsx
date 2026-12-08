import { api } from '../api/contracts';
import { loginUrl } from '../api/client';
import { useResource } from '../hooks/useResource';

import Status from './Status';

export default function GitHubConnection() {

    const profile = useResource(api.githubProfile);

    return (
        <section className="panel github-connection">

            <div className="connection-header">

                <div>
                    <span className="eyebrow">
                        INTEGRATION
                    </span>

                    <h2>GitHub connection</h2>

                    <p>
                        Verify your live connection to
                        the GitHub REST API.
                    </p>
                </div>

                <button
                    disabled={profile.loading}
                    onClick={profile.refresh}
                >
                    {profile.loading
                        ? 'Verifying...'
                        : 'Verify connection'}
                </button>

            </div>

            <Status
                {...profile}
                retry={profile.refresh}
                empty={!profile.data}
            >

                {profile.data && (

                    <div className="github-profile">

                        <img
                            src={profile.data.avatar_url}
                            alt="GitHub avatar"
                            className="github-avatar"
                        />

                        <div className="github-profile-info">

                            <span className="connection-success">
                                Connected to GitHub
                            </span>

                            <h3>
                                {profile.data.name
                                    || profile.data.login}
                            </h3>

                            <p>
                                @{profile.data.login}
                            </p>

                            <p>
                                Public repositories:
                                {' '}
                                {profile.data.public_repos ?? '—'}
                            </p>

                            <a
                                href={
                                    'https://github.com/'
                                    + encodeURIComponent(
                                        profile.data.login
                                    )
                                }
                                target="_blank"
                                rel="noopener noreferrer"
                                className="github-profile-link"
                            >
                                View GitHub profile ↗
                            </a>

                        </div>

                    </div>

                )}

            </Status>

            {profile.error?.status === 401 && (

                <a
                    href={loginUrl}
                    className="button primary"
                >
                    Reconnect GitHub
                </a>

            )}

        </section>
    );
}