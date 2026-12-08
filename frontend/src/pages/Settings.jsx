import PageHeader from '../components/PageHeader';
import GitHubConnection from '../components/GitHubConnection';

export default function Settings({ user }) {

    const profileFields = [
        ['Display name', user.displayName],
        ['Username', user.githubUsername],
        ['GitHub ID', user.githubId],
        ['Joined', user.createdAt]
    ];

    return (
        <>

            <PageHeader
                title="Settings"
                description={
                    'Manage your GitMind identity '
                    + 'and integrations.'
                }
            />

            <section className="panel">

                <h2>Account profile</h2>

                <dl>

                    {profileFields.map(([label, value]) => (

                        <div
                            className="item"
                            key={label}
                        >

                            <dt>{label}</dt>

                            <dd>{value || '—'}</dd>

                        </div>

                    ))}

                </dl>

                <p>
                    Authentication is managed by GitHub.
                    Session credentials remain on the backend.
                </p>

            </section>

            <GitHubConnection />

        </>
    );
}